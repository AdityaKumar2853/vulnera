package com.vulnera.scanner.rule;

import com.github.javaparser.ast.CompilationUnit;
import com.vulnera.scanner.model.ScannerFinding;

import java.io.File;
import java.util.List;

public interface Rule {
    String getId();
    String getName();
    String getDescription();
    String getSeverity();
    List<ScannerFinding> evaluate(CompilationUnit ast, File file);
}
