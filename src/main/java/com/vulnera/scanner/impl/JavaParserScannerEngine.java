package com.vulnera.scanner.impl;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.vulnera.scanner.ScannerEngine;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.Rule;
import com.vulnera.scanner.rule.impl.CommandInjectionRule;
import com.vulnera.scanner.rule.impl.PathTraversalRule;
import com.vulnera.scanner.rule.impl.SqlInjectionRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class JavaParserScannerEngine implements ScannerEngine {

    private static final Logger log = LoggerFactory.getLogger(JavaParserScannerEngine.class);

    private final List<Rule> rules;

    public JavaParserScannerEngine() {
        this.rules = new ArrayList<>();
        this.rules.add(new SqlInjectionRule());
        this.rules.add(new CommandInjectionRule());
        this.rules.add(new PathTraversalRule());
    }

    public JavaParserScannerEngine(List<Rule> customRules) {
        this.rules = customRules;
    }

    @Override
    public List<ScannerFinding> scanProject(File projectRoot) {
        log.info("Starting SAST scan on project root: {}", projectRoot.getAbsolutePath());
        return scanDirectory(projectRoot);
    }

    @Override
    public List<ScannerFinding> scanDirectory(File directory) {
        log.debug("Scanning directory: {}", directory.getAbsolutePath());
        List<ScannerFinding> findings = new ArrayList<>();
        if (!directory.exists() || !directory.isDirectory()) {
            log.warn("Target directory path does not exist or is not a directory: {}", directory.getAbsolutePath());
            return findings;
        }

        try (Stream<Path> walk = Files.walk(directory.toPath())) {
            List<File> javaFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .map(Path::toFile)
                    .collect(Collectors.toList());

            log.info("Found {} Java files to analyze", javaFiles.size());
            for (File file : javaFiles) {
                findings.addAll(scanSingleFile(file));
            }
        } catch (IOException e) {
            log.error("Failed to walk directory path: {}", directory.getAbsolutePath(), e);
        }

        return findings;
    }

    @Override
    public List<ScannerFinding> scanSingleFile(File file) {
        log.debug("Scanning single file: {}", file.getName());
        List<ScannerFinding> findings = new ArrayList<>();
        if (!file.exists() || !file.isFile() || !file.getName().endsWith(".java")) {
            return findings;
        }

        try {
            CompilationUnit cu = StaticJavaParser.parse(file);
            for (Rule rule : rules) {
                findings.addAll(rule.evaluate(cu, file));
            }
        } catch (FileNotFoundException e) {
            log.error("Java source file not found: {}", file.getAbsolutePath(), e);
        } catch (Exception e) {
            log.error("AST Parsing failed for file: {}", file.getAbsolutePath(), e);
        }

        return findings;
    }

    @Override
    public List<ScannerFinding> scanChangedFiles(File projectRoot, List<File> changedFiles) {
        log.info("Scanning {} changed files within project: {}", changedFiles.size(), projectRoot.getName());
        List<ScannerFinding> findings = new ArrayList<>();
        for (File file : changedFiles) {
            File absFile = file.isAbsolute() ? file : new File(projectRoot, file.getPath());
            findings.addAll(scanSingleFile(absFile));
        }
        return findings;
    }
}
