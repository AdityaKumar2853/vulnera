package com.vulnera.backend.service;

import com.vulnera.backend.dto.*;
import com.vulnera.backend.security.UserPrincipal;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface ProjectService {
    ProjectResponseDto createProject(ProjectRequestDto request, UserPrincipal userPrincipal);
    List<ProjectResponseDto> getAllProjects(UserPrincipal userPrincipal);
    ProjectResponseDto getProjectById(UUID id, UserPrincipal userPrincipal);
    ProjectResponseDto renameProject(UUID id, ProjectRequestDto request, UserPrincipal userPrincipal);
    ProjectResponseDto registerLocalFolder(UUID id, LocalRegisterRequestDto request, UserPrincipal userPrincipal);
    ProjectResponseDto cloneGitRepository(UUID id, CloneRequestDto request, UserPrincipal userPrincipal);
    ProjectResponseDto uploadZip(UUID id, MultipartFile file, UserPrincipal userPrincipal);
    String getFileContent(UUID id, String filePath, UserPrincipal userPrincipal);
    void deleteProject(UUID id, UserPrincipal userPrincipal);
}
