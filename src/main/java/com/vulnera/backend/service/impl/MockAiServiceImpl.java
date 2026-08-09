package com.vulnera.backend.service.impl;

import com.vulnera.backend.dto.AiExplanationResponseDto;
import com.vulnera.backend.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MockAiServiceImpl implements AiService {
    private static final Logger log = LoggerFactory.getLogger(MockAiServiceImpl.class);

    @Override
    public AiExplanationResponseDto getVulnerabilityExplanation(String ruleId, String codeSnippet, String message) {
        log.info("Generating mock AI explanation for rule: {}", ruleId);
        
        String explanation;
        String risk;
        String remediation;
        String secureExample;
        String owaspReference;

        if (ruleId.contains("SQL")) {
            explanation = "The application constructs SQL queries by concatenating raw user input directly into query strings. This allows untrusted parameters to alter query structures, leading to unauthorized database reads, modifications, or administrative overrides.";
            risk = "CRITICAL: Complete database compromise, arbitrary data leakage, or data deletion.";
            remediation = "Always parameterize input fields using PreparedStatement query placeholders (e.g. '?') instead of dynamic string concatenation.";
            secureExample = "String query = \"SELECT * FROM users WHERE username = ? AND password = ?\";\n" +
                            "PreparedStatement stmt = conn.prepareStatement(query);\n" +
                            "stmt.setString(1, username);\n" +
                            "stmt.setString(2, password);\n" +
                            "ResultSet rs = stmt.executeQuery();";
            owaspReference = "OWASP A03:2021-Injection (https://owasp.org/Top10/A03_2021-Injection/)";
        } else if (ruleId.contains("CMD") || ruleId.contains("COMMAND")) {
            explanation = "The code triggers an operating system process using dynamic variables. Attacking parameters appending shell control operators (like ';', '&', or '|') can execute arbitrary shell commands inside the server system environment.";
            risk = "CRITICAL: Remote Code Execution (RCE) and host server takeover.";
            remediation = "Avoid running shell processes dynamically. If required, sanitize arguments or use specific process builders executing strict token arguments without invoking process shells.";
            secureExample = "ProcessBuilder pb = new ProcessBuilder(\"ping\", \"-c\", \"3\", targetIpAddress);\n" +
                            "Process p = pb.start();";
            owaspReference = "OWASP A03:2021-Injection / CWE-78";
        } else if (ruleId.contains("PATH") || ruleId.contains("TRAVERSAL")) {
            explanation = "The application reads file paths resolved directly from untrusted input parameters. An attacker can use directory traversal sequences (like '../../') to read sensitive host server system files.";
            risk = "HIGH: Arbitrary local file disclosure (LFI) exposing database configs or SSH keys.";
            remediation = "Normalize paths using normalized paths resolution and assert that the file starts with the designated root storage directory before reading.";
            secureExample = "Path base = Paths.get(\"/var/www/uploads\").normalize();\n" +
                            "Path target = base.resolve(inputFilename).normalize();\n" +
                            "if (!target.startsWith(base)) {\n" +
                            "    throw new SecurityException(\"Unauthorized directory escape attempt\");\n" +
                            "}";
            owaspReference = "OWASP A01:2021-Broken Access Control / CWE-22";
        } else if (ruleId.contains("SECRET") || ruleId.contains("HARDCODED")) {
            explanation = "Cryptographic tokens, private credentials, or API keys are stored directly inside the code in plain text. If source repositories are exposed, passwords leak instantly.";
            risk = "HIGH: Credential exposure leading to API keys or external service compromise.";
            remediation = "Inject credentials at runtime using environment variables or configuration vaults (e.g. HashiCorp Vault or Spring Cloud Config).";
            secureExample = "String apiKey = System.getenv(\"API_KEY\");\n" +
                            "if (apiKey == null) {\n" +
                            "    throw new IllegalStateException(\"API_KEY environment variable is not defined\");\n" +
                            "}";
            owaspReference = "OWASP A02:2021-Cryptographic Failures / CWE-798";
        } else {
            explanation = "The static rule engine identified a potential vulnerability matching: " + message;
            risk = "MEDIUM: Potential security posture compromise or compliance non-conformance.";
            remediation = "Review the AST trace to inspect if variable values originate from external user parameters. Restrict access scopes and parameterize variable calls.";
            secureExample = "// Restrict execution scopes and sanitize parameter targets\n" +
                            "// Ensure variables are validated before invocation.";
            owaspReference = "OWASP A04:2021-Insecure Design / CWE-CWE";
        }

        return new AiExplanationResponseDto(explanation, risk, remediation, secureExample, owaspReference);
    }
}
