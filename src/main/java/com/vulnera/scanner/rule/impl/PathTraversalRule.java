package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

public class PathTraversalRule extends BaseVisitorRule {

    @Override
    public String id() {
        return "OWASP-PATH-02";
    }

    @Override
    public String name() {
        return "Path Traversal via Dynamic File Paths";
    }

    @Override
    public String severity() {
        return "MEDIUM";
    }

    @Override
    public String description() {
        return "Detects variables concatenated into file operations, creating directory traversal vulnerabilities.";
    }

    @Override
    public String owasp() {
        return "A01:2021-Broken Access Control";
    }

    @Override
    public String cwe() {
        return "CWE-22";
    }

    @Override
    public String remediation() {
        return "User controlled parameters should not be concatenated directly to resolve file paths. Sanitize the path to resolve inside sandbox directories before file constructor initialization.";
    }

    @Override
    public String examples() {
        return "Vulnerable:\n" +
                "File file = new File(\"/var/data/\" + path);\n\n" +
                "Secure:\n" +
                "Path path = Paths.get(\"/var/data/\", input).normalize();\n" +
                "if (!path.startsWith(\"/var/data/\")) {\n" +
                "    throw new SecurityException(\"Access denied\");\n" +
                "}";
    }

    @Override
    public void visit(ObjectCreationExpr n, Void arg) {
        super.visit(n, arg);

        String typeName = n.getType().getNameAsString();
        if (typeName.equals("File") || typeName.equals("FileInputStream") || typeName.equals("FileReader")) {
            if (n.getArguments().size() > 0) {
                Expression pathExpr = n.getArgument(0);
                if (isDynamicExpression(pathExpr)) {
                    int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                    findings.add(new ScannerFinding(
                            id(),
                            "Potential Path Traversal: File path constructed dynamically via concatenation.",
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

    @Override
    public void visit(MethodCallExpr n, Void arg) {
        super.visit(n, arg);

        String methodName = n.getNameAsString();
        String scopeName = n.getScope().map(s -> s.toString()).orElse("");
        if (methodName.equals("get") && (scopeName.equals("Paths") || scopeName.endsWith("Path"))) {
            if (n.getArguments().size() > 0) {
                Expression pathExpr = n.getArgument(0);
                if (isDynamicExpression(pathExpr)) {
                    int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                    findings.add(new ScannerFinding(
                            id(),
                            "Potential Path Traversal: Paths.get constructed dynamically.",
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

    private boolean isDynamicExpression(Expression expr) {
        if (expr instanceof BinaryExpr) {
            BinaryExpr be = (BinaryExpr) expr;
            if (be.getOperator() == BinaryExpr.Operator.PLUS) {
                return isVariableOrMethodCall(be.getLeft()) || isVariableOrMethodCall(be.getRight());
            }
        }
        return false;
    }

    private boolean isVariableOrMethodCall(Expression expr) {
        if (expr instanceof BinaryExpr) {
            return isDynamicExpression(expr);
        }
        return !(expr.isLiteralExpr());
    }
}
