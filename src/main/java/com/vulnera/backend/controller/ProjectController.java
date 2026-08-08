package com.vulnera.backend.controller;

import com.vulnera.backend.dto.*;
import com.vulnera.backend.security.UserPrincipal;
import com.vulnera.backend.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
@Tag(name = "Project Management", description = "Endpoints for creating projects, associating local directories, cloning git repos, and uploading codebase ZIPs.")
public class ProjectController {

    private static final Logger log = LoggerFactory.getLogger(ProjectController.class);

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @Operation(summary = "Create a new project", description = "Initializes a pending project record linked to the authenticated user.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Project created successfully"),
            @ApiResponse(responseCode = "400", description = "Project name already exists or validation failed")
    })
    public ResponseEntity<ProjectResponseDto> createProject(
            @Valid @RequestBody ProjectRequestDto request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to create project: {} by user: {}", request.getName(), userPrincipal.getUsername());
        ProjectResponseDto response = projectService.createProject(request, userPrincipal);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "List user's projects", description = "Retrieves all projects owned by the authenticated caller.")
    @ApiResponse(responseCode = "200", description = "Projects list retrieved successfully")
    public ResponseEntity<List<ProjectResponseDto>> getAllProjects(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.debug("REST request to fetch all projects for user: {}", userPrincipal.getUsername());
        List<ProjectResponseDto> response = projectService.getAllProjects(userPrincipal);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get project details", description = "Queries project metadata and linked scan run histories by Project ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Project details returned successfully"),
            @ApiResponse(responseCode = "404", description = "Specified project ID does not exist")
    })
    public ResponseEntity<ProjectResponseDto> getProjectById(
            @Parameter(description = "UUID of the project to retrieve", required = true)
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.debug("REST request to fetch details for project ID: {}", id);
        ProjectResponseDto response = projectService.getProjectById(id, userPrincipal);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/rename")
    @Operation(summary = "Rename a project", description = "Updates the display name of a project after validating uniqueness.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Project renamed successfully"),
            @ApiResponse(responseCode = "400", description = "Proposed project name already exists or validation failed"),
            @ApiResponse(responseCode = "404", description = "Specified project ID does not exist")
    })
    public ResponseEntity<ProjectResponseDto> renameProject(
            @Parameter(description = "UUID of the project to rename", required = true)
            @PathVariable UUID id,
            @Valid @RequestBody ProjectRequestDto request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to rename project ID: {} to: {}", id, request.getName());
        ProjectResponseDto response = projectService.renameProject(id, request, userPrincipal);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/register-local")
    @Operation(summary = "Register local directory", description = "Binds an existing local directory folder path on the server filesystem to the project.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Local folder registered successfully"),
            @ApiResponse(responseCode = "400", description = "Specified path does not exist or is not a directory"),
            @ApiResponse(responseCode = "404", description = "Specified project ID does not exist")
    })
    public ResponseEntity<ProjectResponseDto> registerLocalFolder(
            @Parameter(description = "UUID of the project to configure", required = true)
            @PathVariable UUID id,
            @Valid @RequestBody LocalRegisterRequestDto request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to register local path: {} for project ID: {}", request.getSourcePath(), id);
        ProjectResponseDto response = projectService.registerLocalFolder(id, request, userPrincipal);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/clone")
    @Operation(summary = "Clone remote Git repository", description = "Triggers a local git clone operation of a remote Git repository to the storage path.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Repository cloned successfully"),
            @ApiResponse(responseCode = "400", description = "Git clone failed or invalid Git URL"),
            @ApiResponse(responseCode = "404", description = "Specified project ID does not exist")
    })
    public ResponseEntity<ProjectResponseDto> cloneGitRepository(
            @Parameter(description = "UUID of the project to configure", required = true)
            @PathVariable UUID id,
            @Valid @RequestBody CloneRequestDto request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to clone repository: {} for project ID: {}", request.getGitUrl(), id);
        ProjectResponseDto response = projectService.cloneGitRepository(id, request, userPrincipal);
        return ResponseEntity.ok(response);
    }

    @PostMapping(value = "/{id}/upload-zip", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload codebase ZIP file", description = "Accepts a multipart file upload of a ZIP archive and extracts it to the storage path.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "ZIP file uploaded and extracted successfully"),
            @ApiResponse(responseCode = "400", description = "Empty file, non-ZIP format, or extraction traversal failure"),
            @ApiResponse(responseCode = "404", description = "Specified project ID does not exist")
    })
    public ResponseEntity<ProjectResponseDto> uploadZip(
            @Parameter(description = "UUID of the project to configure", required = true)
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to upload ZIP for project ID: {}", id);
        ProjectResponseDto response = projectService.uploadZip(id, file, userPrincipal);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/file-content")
    @Operation(summary = "Get file content", description = "Reads a source file content within the project repository context securely.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "File content retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid file path, path traversal attempt, or read error"),
            @ApiResponse(responseCode = "404", description = "Project or file not found")
    })
    public ResponseEntity<String> getFileContent(
            @Parameter(description = "UUID of the project", required = true)
            @PathVariable UUID id,
            @RequestParam("filePath") String filePath,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to fetch file content for path: {} in project ID: {}", filePath, id);
        String content = projectService.getFileContent(id, filePath, userPrincipal);
        return ResponseEntity.ok(content);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a project", description = "Removes the project record, its scan history, and cleans up any downloaded/extracted disk storage.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Project deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Specified project ID does not exist")
    })
    public ResponseEntity<Void> deleteProject(
            @Parameter(description = "UUID of the project to delete", required = true)
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to delete project ID: {}", id);
        projectService.deleteProject(id, userPrincipal);
        return ResponseEntity.noContent().build();
    }
}
