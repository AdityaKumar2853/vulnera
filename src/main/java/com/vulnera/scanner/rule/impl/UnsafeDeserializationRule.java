package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.expr.MethodCallExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

public class UnsafeDeserializationRule extends BaseVisitorRule {

    @Override
    public String id() {
        return "OWASP-DESERIALIZATION-07";
    }

    @Override
    public String name() {
        return "Unsafe Deserialization of Java Objects";
    }

    @Override
    public String severity() {
        return "CRITICAL";
    }

    @Override
    public String description() {
        return "Detects standard object deserialization calls (ObjectInputStream.readObject) without validation filters, leading to potential Remote Code Execution (RCE).";
    }

    @Override
    public String owasp() {
        return "A08:2021-Software and Data Integrity Failures";
    }

    @Override
    public String cwe() {
        return "CWE-502";
    }

    @Override
    public String remediation() {
        return "Avoid standard Java deserialization of untrusted streams. If required, implement Java serial filters (using ObjectInputFilter) to whitelist permitted classes before object resolution.";
    }

    @Override
    public String examples() {
        return "Vulnerable:\n" +
                "ObjectInputStream ois = new ObjectInputStream(in);\n" +
                "Object obj = ois.readObject();\n\n" +
                "Secure:\n" +
                "ObjectInputStream ois = new ObjectInputStream(in);\n" +
                "ois.setObjectInputFilter(filter);\n" +
                "Object obj = ois.readObject();";
    }

    @Override
    public void visit(MethodCallExpr n, Void arg) {
        super.visit(n, arg);

        String methodName = n.getNameAsString();
        if (methodName.equals("readObject")) {
            boolean hasFilter = false;
            com.github.javaparser.ast.body.MethodDeclaration parentMethod = n.findAncestor(com.github.javaparser.ast.body.MethodDeclaration.class).orElse(null);
            if (parentMethod != null) {
                java.util.List<MethodCallExpr> calls = parentMethod.findAll(MethodCallExpr.class);
                for (MethodCallExpr call : calls) {
                    if (call.getNameAsString().equals("setObjectInputFilter") || call.getNameAsString().equals("setFilter")) {
                        hasFilter = true;
                        break;
                    }
                }
            }

            if (!hasFilter) {
                int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                findings.add(new ScannerFinding(
                        id(),
                        "Potential Unsafe Deserialization: call to readObject() on ObjectInputStream without serial filtering.",
                        severity(),
                        currentFile.getAbsolutePath().replace("\\", "/"),
                        line,
                        line,
                        remediation()
                ));
            }
        }
    }
}
