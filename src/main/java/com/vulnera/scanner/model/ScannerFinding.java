package com.vulnera.scanner.model;

public record ScannerFinding(
    String ruleId,
    String message,
    String severity,
    String filePath,
    int startLine,
    int endLine,
    String explanation
) {}
