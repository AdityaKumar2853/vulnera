package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

import java.util.regex.Pattern;

public class HardcodedSecretsRule extends BaseVisitorRule {

    private static final Pattern SECRET_VAR_PATTERN = Pattern.compile(
            "(?i).*(password|secret|apikey|token|privatekey|private_key|authkey|credential|passphrase).*"
    );

    @Override
    public String id() {
        return "OWASP-SECRETS-04";
    }

    @Override
    public String name() {
        return "Hardcoded Secrets Detection";
    }

    @Override
    public String severity() {
        return "HIGH";
    }

    @Override
    public String description() {
        return "Detects plaintext sensitive authentication keys, passwords, or tokens hardcoded directly in variable initializers.";
    }

    @Override
    public String owasp() {
        return "A02:2021-Cryptographic Failures";
    }

    @Override
    public String cwe() {
        return "CWE-798";
    }

    @Override
    public String remediation() {
        return "Do not hardcode secrets in source code. Load sensitive keys from environment variables or use safe cloud-based credentials stores (e.g. AWS Secrets Manager, HashiCorp Vault).";
    }

    @Override
    public String examples() {
        return "Vulnerable:\n" +
                "String apiKey = \"92a3b123c5\";\n\n" +
                "Secure:\n" +
                "String apiKey = System.getenv(\"VULNERA_API_KEY\");";
    }

    @Override
    public void visit(VariableDeclarator n, Void arg) {
        super.visit(n, arg);

        String varName = n.getNameAsString();
        if (SECRET_VAR_PATTERN.matcher(varName).matches()) {
            n.getInitializer().ifPresent(init -> {
                if (init instanceof StringLiteralExpr) {
                    String secretValue = ((StringLiteralExpr) init).getValue();
                    if (secretValue.length() > 3 && !secretValue.startsWith("${") && !secretValue.endsWith("}")) {
                        int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                        findings.add(new ScannerFinding(
                                id(),
                                "Potential Hardcoded Secret: Variable '" + varName + "' is assigned a plaintext string literal.",
                                severity(),
                                currentFile.getAbsolutePath().replace("\\", "/"),
                                line,
                                line,
                                remediation()
                        ));
                    }
                }
            });
        }
    }
}
