package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.expr.MethodCallExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

import java.util.Arrays;
import java.util.List;

public class WeakCryptoRule extends BaseVisitorRule {

    private static final List<String> WEAK_ALGORITHMS = Arrays.asList(
            "MD5", "SHA-1", "DES", "RC4", "BLOWFISH"
    );

    @Override
    public String id() {
        return "OWASP-CRYPTO-05";
    }

    @Override
    public String name() {
        return "Weak Cryptographic Algorithms";
    }

    @Override
    public String severity() {
        return "HIGH";
    }

    @Override
    public String description() {
        return "Detects usage of broken or weak cryptographic algorithms (such as MD5, SHA-1, DES, or RC4) for hashing or encryption.";
    }

    @Override
    public String owasp() {
        return "A02:2021-Cryptographic Failures";
    }

    @Override
    public String cwe() {
        return "CWE-327";
    }

    @Override
    public String remediation() {
        return "Upgrade cryptography configurations to strong secure standards. Use SHA-256 or SHA-512 for digests, and AES (with minimum 128-bit key size) for cipher encryption.";
    }

    @Override
    public String examples() {
        return "Vulnerable:\n" +
                "MessageDigest md = MessageDigest.getInstance(\"MD5\");\n\n" +
                "Secure:\n" +
                "MessageDigest md = MessageDigest.getInstance(\"SHA-256\");";
    }

    @Override
    public void visit(MethodCallExpr n, Void arg) {
        super.visit(n, arg);

        String scopeName = n.getScope().map(s -> s.toString()).orElse("");
        String methodName = n.getNameAsString();

        if (methodName.equals("getInstance") && (scopeName.equals("MessageDigest") || scopeName.equals("Cipher"))) {
            if (n.getArguments().size() > 0) {
                n.getArgument(0).ifStringLiteralExpr(sle -> {
                    String algorithm = sle.getValue().toUpperCase();
                    for (String weak : WEAK_ALGORITHMS) {
                        if (algorithm.startsWith(weak)) {
                            int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                            findings.add(new ScannerFinding(
                                    id(),
                                    "Potential Weak Cryptographic Algorithm: Resolved algorithm '" + sle.getValue() + "' which is deprecated.",
                                    severity(),
                                    currentFile.getAbsolutePath().replace("\\", "/"),
                                    line,
                                    line,
                                    remediation()
                            ));
                            break;
                        }
                    }
                });
            }
        }
    }
}
