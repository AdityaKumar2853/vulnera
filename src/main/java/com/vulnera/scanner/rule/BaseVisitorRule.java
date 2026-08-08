package com.vulnera.scanner.rule;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;
import com.vulnera.scanner.model.ScannerFinding;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public abstract class BaseVisitorRule extends VoidVisitorAdapter<Void> implements Rule {
    protected List<ScannerFinding> findings = new ArrayList<>();
    protected File currentFile;

    @Override
    public synchronized List<ScannerFinding> evaluate(CompilationUnit ast, File file) {
        this.findings = new ArrayList<>();
        this.currentFile = file;
        ast.accept(this, null);
        return findings;
    }
}
