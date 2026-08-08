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

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-SQLI-01")));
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

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-COMMAND-01")));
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

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-PATH-02")));
    }

    @Test
    public void scanSingleFile_XmlInjectionDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "public class XmlUtility {\n" +
                "    public String buildXml(String name) {\n" +
                "        return \"<user><name>\" + name + \"</name></user>\";\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("XmlUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-XMLI-01")));
    }

    @Test
    public void scanSingleFile_XxeDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "import javax.xml.parsers.DocumentBuilderFactory;\n" +
                "public class ParserUtility {\n" +
                "    public void parse() throws Exception {\n" +
                "        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();\n" +
                "        dbf.newDocumentBuilder();\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("ParserUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-XXE-03")));
    }

    @Test
    public void scanSingleFile_HardcodedSecretDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "public class AuthUtility {\n" +
                "    private String apiKey = \"secretKey123aB\";\n" +
                "}\n";

        Path file = tempDir.resolve("AuthUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-SECRETS-04")));
    }

    @Test
    public void scanSingleFile_WeakCryptoDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "import java.security.MessageDigest;\n" +
                "public class HashUtility {\n" +
                "    public void getHash() throws Exception {\n" +
                "        MessageDigest md = MessageDigest.getInstance(\"MD5\");\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("HashUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-CRYPTO-05")));
    }

    @Test
    public void scanSingleFile_WeakRandomDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "import java.util.Random;\n" +
                "public class RandomUtility {\n" +
                "    public int getRandom() {\n" +
                "        Random r = new Random();\n" +
                "        return r.nextInt();\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("RandomUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-RANDOM-06")));
    }

    @Test
    public void scanSingleFile_UnsafeDeserializationDetected(@TempDir Path tempDir) throws IOException {
        String code = "package com.example;\n" +
                "import java.io.ObjectInputStream;\n" +
                "import java.io.InputStream;\n" +
                "public class SerialUtility {\n" +
                "    public Object deserialize(InputStream in) throws Exception {\n" +
                "        ObjectInputStream ois = new ObjectInputStream(in);\n" +
                "        return ois.readObject();\n" +
                "    }\n" +
                "}\n";

        Path file = tempDir.resolve("SerialUtility.java");
        Files.writeString(file, code);

        List<ScannerFinding> findings = scannerEngine.scanSingleFile(file.toFile());

        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("OWASP-DESERIALIZATION-07")));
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
