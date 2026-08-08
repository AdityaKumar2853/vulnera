package com.vulnera.backend.service;

import com.vulnera.backend.dto.ProjectRequestDto;
import com.vulnera.backend.entity.Project;
import com.vulnera.backend.entity.User;
import com.vulnera.backend.exception.BadRequestException;
import com.vulnera.backend.repository.ProjectRepository;
import com.vulnera.backend.repository.UserRepository;
import com.vulnera.backend.security.UserPrincipal;
import com.vulnera.backend.service.impl.ProjectServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    private ProjectService projectService;

    @BeforeEach
    public void setup() {
        projectService = new ProjectServiceImpl(projectRepository, userRepository, "c:/vulnera/storage/projects");
    }

    @Test
    public void createProject_Success() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(userId, "devuser", "dev@vulnera.com", "password", Collections.emptyList());
        User user = new User();
        user.setId(userId);
        user.setUsername("devuser");

        ProjectRequestDto request = new ProjectRequestDto();
        request.setName("test-project");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(projectRepository.existsByUserAndName(user, "test-project")).thenReturn(false);
        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        projectService.createProject(request, principal);

        verify(projectRepository, times(1)).save(any(Project.class));
    }

    @Test
    public void createProject_DuplicateName_ThrowsBadRequestException() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(userId, "devuser", "dev@vulnera.com", "password", Collections.emptyList());
        User user = new User();
        user.setId(userId);
        user.setUsername("devuser");

        ProjectRequestDto request = new ProjectRequestDto();
        request.setName("test-project");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(projectRepository.existsByUserAndName(user, "test-project")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> projectService.createProject(request, principal));
        verify(projectRepository, never()).save(any(Project.class));
    }
}
