package com.vulnera.scanner;

import com.vulnera.scanner.model.ScannerFinding;

import java.io.File;
import java.util.List;

public interface ScannerEngine {
    List<ScannerFinding> scanProject(File projectRoot);
    List<ScannerFinding> scanDirectory(File directory);
    List<ScannerFinding> scanSingleFile(File file);
    List<ScannerFinding> scanChangedFiles(File projectRoot, List<File> changedFiles);
}
