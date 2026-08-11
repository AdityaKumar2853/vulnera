package com.vulnera.backend.repository;

import com.vulnera.backend.entity.ScanRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ScanRunRepository extends JpaRepository<ScanRun, UUID> {
    List<ScanRun> findByProjectIdOrderByCreatedAtDesc(UUID projectId);
}
