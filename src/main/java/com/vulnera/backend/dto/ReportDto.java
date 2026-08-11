package com.vulnera.backend.dto;

import com.vulnera.backend.entity.Finding;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

public class ReportDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private String projectName;
    private String scanDate;
    private String scanId;
    
    private int criticalCount;
    private int highCount;
    private int mediumCount;
    private int lowCount;
    
    private double riskScore;
    
    // Comparison metrics with previous scan
    private boolean hasPreviousScan;
    private int findingsCountDiff;
    private double riskScoreDiff;
    
    private Map<String, Integer> owaspCounts;
    private Map<String, Integer> cweCounts;
    private List<Finding> findingsList;
    private List<String> recommendations;

    public ReportDto() {}

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getScanDate() {
        return scanDate;
    }

    public void setScanDate(String scanDate) {
        this.scanDate = scanDate;
    }

    public String getScanId() {
        return scanId;
    }

    public void setScanId(String scanId) {
        this.scanId = scanId;
    }

    public int getCriticalCount() {
        return criticalCount;
    }

    public void setCriticalCount(int criticalCount) {
        this.criticalCount = criticalCount;
    }

    public int getHighCount() {
        return highCount;
    }

    public void setHighCount(int highCount) {
        this.highCount = highCount;
    }

    public int getMediumCount() {
        return mediumCount;
    }

    public void setMediumCount(int mediumCount) {
        this.mediumCount = mediumCount;
    }

    public int getLowCount() {
        return lowCount;
    }

    public void setLowCount(int lowCount) {
        this.lowCount = lowCount;
    }

    public double getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(double riskScore) {
        this.riskScore = riskScore;
    }

    public boolean isHasPreviousScan() {
        return hasPreviousScan;
    }

    public void setHasPreviousScan(boolean hasPreviousScan) {
        this.hasPreviousScan = hasPreviousScan;
    }

    public int getFindingsCountDiff() {
        return findingsCountDiff;
    }

    public void setFindingsCountDiff(int findingsCountDiff) {
        this.findingsCountDiff = findingsCountDiff;
    }

    public double getRiskScoreDiff() {
        return riskScoreDiff;
    }

    public void setRiskScoreDiff(double riskScoreDiff) {
        this.riskScoreDiff = riskScoreDiff;
    }

    public Map<String, Integer> getOwaspCounts() {
        return owaspCounts;
    }

    public void setOwaspCounts(Map<String, Integer> owaspCounts) {
        this.owaspCounts = owaspCounts;
    }

    public Map<String, Integer> getCweCounts() {
        return cweCounts;
    }

    public void setCweCounts(Map<String, Integer> cweCounts) {
        this.cweCounts = cweCounts;
    }

    public List<Finding> getFindingsList() {
        return findingsList;
    }

    public void setFindingsList(List<Finding> findingsList) {
        this.findingsList = findingsList;
    }

    public List<String> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<String> recommendations) {
        this.recommendations = recommendations;
    }
}
