package com.vulnera.scanner;

import com.vulnera.scanner.impl.JavaParserScannerEngine;
import com.vulnera.scanner.model.ScannerFinding;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ScannerEngineTest {

    private ScannerEngine scannerEngine;

    @BeforeEach
    public void setup() {
        scannerEngine = new JavaParserScannerEngine();
    }

    @Test
    public void scanSingleFile_SqlInjectionDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "import java.sql.Connection;\n" +
                "import java.sql.Statement;\n" +
                "public class DBUtility {\n" +
                "    public void queryUser(Connection conn, String user) throws Exception {\n" +
                "        Statement stmt = conn.createStatement();\n" +
                "        stmt.executeQuery(\"SELECT * FROM users WHERE name = '\" + user + \"'\");\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("DBUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertEquals(1, findings.size());
        ScannerFinding finding = findings.get(0);
        assertEquals("OWASP-SQLI-01", finding.ruleId());
        assertEquals("HIGH", finding.severity());
        assertTrue(finding.filePath().endsWith("DBUtility.java"));
    }

    @Test
    public void scanSingleFile_CommandInjectionDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "public class CmdUtility {\n" +
                "    public void runCmd(String parameter) throws Exception {\n" +
                "        Runtime.getRuntime().exec(\"ping \" + parameter);\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("CmdUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertEquals(1, findings.size());
        ScannerFinding finding = findings.get(0);
        assertEquals("OWASP-COMMAND-01", finding.ruleId());
        assertEquals("CRITICAL", finding.severity());
    }

    @Test
    public void scanSingleFile_PathTraversalDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "import java.io.File;\n" +
                "public class FileUtility {\n" +
                "    public void openFile(String path) {\n" +
                "        File file = new File(\"/var/data/\" + path);\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("FileUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertEquals(1, findings.size());
        ScannerFinding finding = findings.get(0);
        assertEquals("OWASP-PATH-02", finding.ruleId());
        assertEquals("MEDIUM", finding.severity());
    }

    @Test
    public void scanSingleFile_NoVulnerabilities(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "public class SafeUtility {\n" +
                "    public int add(int a, int b) {\n" +
                "        return a + b;\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("SafeUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertTrue(findings.isEmpty());
    }
}
