package com.vulnera.backend.repository;

import com.vulnera.backend.entity.Finding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FindingRepository extends JpaRepository<Finding, UUID> {
    List<Finding> findByScanRunId(UUID scanRunId);

    @Query("SELECT f FROM Finding f JOIN FETCH f.scanRun sr JOIN FETCH sr.project p JOIN FETCH p.user u WHERE f.id = :id")
    Optional<Finding> findByIdWithScanRunAndProject(@Param("id") UUID id);
}
