package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

public class WeakRandomRule extends BaseVisitorRule {

    @Override
    public String id() {
        return "OWASP-RANDOM-06";
    }

    @Override
    public String name() {
        return "Weak Pseudo-Random Number Generator";
    }

    @Override
    public String severity() {
        return "MEDIUM";
    }

    @Override
    public String description() {
        return "Detects instantiation of java.util.Random instead of SecureRandom. java.util.Random is predictable and insecure for security-sensitive calculations.";
    }

    @Override
    public String owasp() {
        return "A02:2021-Cryptographic Failures";
    }

    @Override
    public String cwe() {
        return "CWE-338";
    }

    @Override
    public String remediation() {
        return "For security-sensitive configurations, cryptographic tokens, or session IDs, replace java.util.Random with java.security.SecureRandom.";
    }

    @Override
    public String examples() {
        return "Vulnerable:\n" +
                "Random r = new Random();\n\n" +
                "Secure:\n" +
                "SecureRandom sr = new SecureRandom();";
    }

    @Override
    public void visit(ObjectCreationExpr n, Void arg) {
        super.visit(n, arg);

        String typeName = n.getType().getNameAsString();
        if (typeName.equals("Random")) {
            int line = n.getBegin().map(pos -> pos.line).orElse(-1);
            findings.add(new ScannerFinding(
                    id(),
                    "Potential Insecure Randomness: java.util.Random is instantiated.",
                    severity(),
                    currentFile.getAbsolutePath().replace("\\", "/"),
                    line,
                    line,
                    remediation()
            ));
        }
    }
}
