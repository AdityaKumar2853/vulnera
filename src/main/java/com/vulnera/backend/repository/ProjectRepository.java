package com.vulnera.backend.repository;

import com.vulnera.backend.entity.Project;
import com.vulnera.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectRepository extends JpaRepository<Project, UUID> {
    List<Project> findByUser(User user);
    Optional<Project> findByUserAndId(User user, UUID id);
    boolean existsByUserAndName(User user, String name);
}
