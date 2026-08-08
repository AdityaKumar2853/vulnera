package com.vulnera.backend.service.impl;

import com.vulnera.backend.dto.*;
import com.vulnera.backend.entity.Project;
import com.vulnera.backend.entity.ProjectType;
import com.vulnera.backend.entity.User;
import com.vulnera.backend.exception.BadRequestException;
import com.vulnera.backend.exception.ResourceNotFoundException;
import com.vulnera.backend.repository.ProjectRepository;
import com.vulnera.backend.repository.UserRepository;
import com.vulnera.backend.security.UserPrincipal;
import com.vulnera.backend.service.ProjectService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
@Transactional
public class ProjectServiceImpl implements ProjectService {

    private static final Logger log = LoggerFactory.getLogger(ProjectServiceImpl.class);

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final String projectsBaseDir;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            UserRepository userRepository,
            @Value("${vulnera.storage.projects-dir}") String projectsBaseDir) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.projectsBaseDir = projectsBaseDir;
    }

    @Override
    public ProjectResponseDto createProject(ProjectRequestDto request, UserPrincipal userPrincipal) {
        log.info("Creating project: {} for user: {}", request.getName(), userPrincipal.getUsername());
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (projectRepository.existsByUserAndName(user, request.getName())) {
            throw new BadRequestException("Project name is already taken");
        }

        Project project = new Project();
        project.setName(request.getName());
        project.setType(ProjectType.PENDING);
        project.setUser(user);

        Project savedProject = projectRepository.save(project);
        return mapToResponseDto(savedProject);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDto> getAllProjects(UserPrincipal userPrincipal) {
        log.debug("Listing all projects for user: {}", userPrincipal.getUsername());
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return projectRepository.findByUser(user).stream()
                .map(this::mapToResponseDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDto getProjectById(UUID id, UserPrincipal userPrincipal) {
        log.debug("Retrieving details of project ID: {}", id);
        Project project = getProjectEntity(id, userPrincipal);
        return mapToResponseDto(project);
    }

    @Override
    public ProjectResponseDto renameProject(UUID id, ProjectRequestDto request, UserPrincipal userPrincipal) {
        log.info("Renaming project ID: {} to: {}", id, request.getName());
        Project project = getProjectEntity(id, userPrincipal);
        User user = project.getUser();

        if (!project.getName().equals(request.getName()) && projectRepository.existsByUserAndName(user, request.getName())) {
            throw new BadRequestException("Project name is already taken");
        }

        project.setName(request.getName());
        Project savedProject = projectRepository.save(project);
        return mapToResponseDto(savedProject);
    }

    @Override
    public ProjectResponseDto registerLocalFolder(UUID id, LocalRegisterRequestDto request, UserPrincipal userPrincipal) {
        log.info("Registering local folder path: {} for project ID: {}", request.getSourcePath(), id);
        Project project = getProjectEntity(id, userPrincipal);

        File dir = new File(request.getSourcePath());
        if (!dir.exists() || !dir.isDirectory()) {
            throw new BadRequestException("Invalid local directory path. Path does not exist or is not a directory.");
        }

        cleanupDiskStorage(project);

        project.setType(ProjectType.LOCAL_FOLDER);
        project.setSourcePath(request.getSourcePath());
        project.setGitUrl(null);

        Project savedProject = projectRepository.save(project);
        return mapToResponseDto(savedProject);
    }

    @Override
    public ProjectResponseDto cloneGitRepository(UUID id, CloneRequestDto request, UserPrincipal userPrincipal) {
        log.info("Cloning Git repository: {} for project ID: {}", request.getGitUrl(), id);
        Project project = getProjectEntity(id, userPrincipal);

        cleanupDiskStorage(project);

        Path targetPath = Paths.get(projectsBaseDir, id.toString());
        try {
            Files.createDirectories(targetPath);
            runGitClone(request.getGitUrl(), targetPath.toString());
        } catch (IOException | InterruptedException e) {
            log.error("Failed to clone repository to path: {}", targetPath, e);
            throw new BadRequestException("Git clone failed: " + e.getMessage());
        }

        project.setType(ProjectType.GIT_REPO);
        project.setSourcePath(targetPath.toAbsolutePath().toString().replace("\\", "/"));
        project.setGitUrl(request.getGitUrl());

        Project savedProject = projectRepository.save(project);
        return mapToResponseDto(savedProject);
    }

    @Override
    public ProjectResponseDto uploadZip(UUID id, MultipartFile file, UserPrincipal userPrincipal) {
        log.info("Uploading ZIP file: {} for project ID: {}", file.getOriginalFilename(), id);
        Project project = getProjectEntity(id, userPrincipal);

        if (file.isEmpty() || !Objects.requireNonNull(file.getOriginalFilename()).endsWith(".zip")) {
            throw new BadRequestException("Please upload a valid non-empty ZIP file.");
        }

        cleanupDiskStorage(project);

        Path targetPath = Paths.get(projectsBaseDir, id.toString());
        try {
            Files.createDirectories(targetPath);
            extractZipStream(file.getInputStream(), targetPath);
        } catch (IOException e) {
            log.error("Failed to extract uploaded zip to path: {}", targetPath, e);
            throw new BadRequestException("ZIP extraction failed: " + e.getMessage());
        }

        project.setType(ProjectType.ZIP_UPLOAD);
        project.setSourcePath(targetPath.toAbsolutePath().toString().replace("\\", "/"));
        project.setGitUrl(null);

        Project savedProject = projectRepository.save(project);
        return mapToResponseDto(savedProject);
    }

    @Override
    public void deleteProject(UUID id, UserPrincipal userPrincipal) {
        log.info("Deleting project ID: {}", id);
        Project project = getProjectEntity(id, userPrincipal);
        cleanupDiskStorage(project);
        projectRepository.delete(project);
    }

    private Project getProjectEntity(UUID id, UserPrincipal userPrincipal) {
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return projectRepository.findByUserAndId(user, id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    }

    private void cleanupDiskStorage(Project project) {
        if (project.getType() == ProjectType.GIT_REPO || project.getType() == ProjectType.ZIP_UPLOAD) {
            if (project.getSourcePath() != null) {
                Path path = Paths.get(project.getSourcePath());
                if (Files.exists(path)) {
                    log.info("Cleaning up local files on disk at path: {}", path);
                    FileSystemUtils.deleteRecursively(path.toFile());
                }
            }
        }
    }

    private void runGitClone(String gitUrl, String destinationDir) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder();
        if (System.getProperty("os.name").toLowerCase().contains("windows")) {
            builder.command("cmd.exe", "/c", "git clone " + gitUrl + " " + destinationDir);
        } else {
            builder.command("sh", "-c", "git clone " + gitUrl + " " + destinationDir);
        }
        builder.redirectErrorStream(true);
        Process process = builder.start();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IOException("Git clone process exited with code " + exitCode);
        }
    }

    private void extractZipStream(InputStream zipInputStream, Path targetDir) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(zipInputStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path resolvedPath = targetDir.resolve(entry.getName()).normalize();
                if (!resolvedPath.startsWith(targetDir)) {
                    throw new IOException("ZIP entry contains invalid path sequence (Directory Traversal attempt)");
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(resolvedPath);
                } else {
                    Files.createDirectories(resolvedPath.getParent());
                    Files.copy(zis, resolvedPath, StandardCopyOption.REPLACE_EXISTING);
                }
                zis.closeEntry();
            }
        }
    }

    private ProjectResponseDto mapToResponseDto(Project project) {
        ProjectResponseDto dto = new ProjectResponseDto();
        dto.setId(project.getId());
        dto.setName(project.getName());
        dto.setType(project.getType().name());
        dto.setSourcePath(project.getSourcePath());
        dto.setGitUrl(project.getGitUrl());
        dto.setCreatedAt(project.getCreatedAt());

        if (project.getScanRuns() != null) {
            dto.setScanRuns(project.getScanRuns().stream().map(run -> {
                ScanRunResponseDto runDto = new ScanRunResponseDto();
                runDto.setId(run.getId());
                runDto.setTargetPath(run.getTargetPath());
                runDto.setStatus(run.getStatus());
                runDto.setTotalFilesScanned(run.getTotalFilesScanned());
                runDto.setTotalFindings(run.getTotalFindings());
                runDto.setCreatedAt(run.getCreatedAt());
                runDto.setUpdatedAt(run.getUpdatedAt());
                return runDto;
            }).collect(Collectors.toList()));
        } else {
            dto.setScanRuns(new ArrayList<>());
        }
        return dto;
    }

    @Override
    public String getFileContent(UUID id, String filePath, UserPrincipal userPrincipal) {
        log.info("Reading file content for project ID: {} path: {}", id, filePath);
        Project project = getProjectEntity(id, userPrincipal);
        if (project.getSourcePath() == null) {
            throw new BadRequestException("Project source path is not configured.");
        }
        
        Path projectRoot = Paths.get(project.getSourcePath()).normalize();
        Path targetFile = projectRoot.resolve(filePath).normalize();
        
        if (!targetFile.startsWith(projectRoot)) {
            throw new BadRequestException("Access denied: File path is outside of project directory.");
        }
        
        if (!Files.exists(targetFile) || !Files.isRegularFile(targetFile)) {
            throw new ResourceNotFoundException("File not found or is not a regular file: " + filePath);
        }
        
        try {
            return Files.readString(targetFile);
        } catch (IOException e) {
            log.error("Failed to read file content for path: {}", targetFile, e);
            throw new BadRequestException("Failed to read file content: " + e.getMessage());
        }
    }
}
