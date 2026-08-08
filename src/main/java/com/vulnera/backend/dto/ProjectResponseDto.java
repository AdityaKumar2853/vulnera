package com.vulnera.backend.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class ProjectResponseDto implements Serializable {

    private UUID id;
    private String name;
    private String type;
    private String sourcePath;
    private String gitUrl;
    private LocalDateTime createdAt;
    private List<ScanRunResponseDto> scanRuns;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getSourcePath() { return sourcePath; }
    public void setSourcePath(String sourcePath) { this.sourcePath = sourcePath; }

    public String getGitUrl() { return gitUrl; }
    public void setGitUrl(String gitUrl) { this.gitUrl = gitUrl; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<ScanRunResponseDto> getScanRuns() { return scanRuns; }
    public void setScanRuns(List<ScanRunResponseDto> scanRuns) { this.scanRuns = scanRuns; }
}
