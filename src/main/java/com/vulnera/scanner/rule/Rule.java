package com.vulnera.scanner.rule;

import com.github.javaparser.ast.CompilationUnit;
import com.vulnera.scanner.model.ScannerFinding;

import java.io.File;
import java.util.List;

public interface Rule {
    String id();
    String name();
    String severity();
    String description();
    String owasp();
    String cwe();
    String remediation();
    String examples();
    List<ScannerFinding> scan(CompilationUnit ast, File file);
}
