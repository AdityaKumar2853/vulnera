package com.vulnera.backend.dto;

import java.io.Serializable;
import java.util.UUID;

public class FindingResponseDto implements Serializable {

    private UUID id;
    private String ruleId;
    private String filePath;
    private int startLine;
    private int endLine;
    private String message;
    private String severity;
    private String explanation;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getRuleId() { return ruleId; }
    public void setRuleId(String ruleId) { this.ruleId = ruleId; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public int getStartLine() { return startLine; }
    public void setStartLine(int startLine) { this.startLine = startLine; }

    public int getEndLine() { return endLine; }
    public void setEndLine(int endLine) { this.endLine = endLine; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
