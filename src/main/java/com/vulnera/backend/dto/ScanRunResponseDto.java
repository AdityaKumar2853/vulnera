package com.vulnera.backend.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class ScanRunResponseDto implements Serializable {

    private UUID id;
    private String targetPath;
    private String status;
    private int totalFilesScanned;
    private int totalFindings;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<FindingResponseDto> findings;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getTargetPath() { return targetPath; }
    public void setTargetPath(String targetPath) { this.targetPath = targetPath; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getTotalFilesScanned() { return totalFilesScanned; }
    public void setTotalFilesScanned(int totalFilesScanned) { this.totalFilesScanned = totalFilesScanned; }

    public int getTotalFindings() { return totalFindings; }
    public void setTotalFindings(int totalFindings) { this.totalFindings = totalFindings; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<FindingResponseDto> getFindings() { return findings; }
    public void setFindings(List<FindingResponseDto> findings) { this.findings = findings; }
}
