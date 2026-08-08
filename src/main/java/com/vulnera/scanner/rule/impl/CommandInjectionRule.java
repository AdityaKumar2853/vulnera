package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

public class CommandInjectionRule extends BaseVisitorRule {

    @Override
    public String id() {
        return "OWASP-COMMAND-01";
    }

    @Override
    public String name() {
        return "Command Injection via Unsanitized Parameters";
    }

    @Override
    public String severity() {
        return "CRITICAL";
    }

    @Override
    public String description() {
        return "Detects variables or method calls passed directly into process execution commands, opening OS injection vectors.";
    }

    @Override
    public String owasp() {
        return "A03:2021-Injection";
    }

    @Override
    public String cwe() {
        return "CWE-78";
    }

    @Override
    public String remediation() {
        return "Avoid executing OS commands using raw string concatenation. Instead, pass command arguments as separate array/list entries using ProcessBuilder constructor arguments.";
    }

    @Override
    public String examples() {
        return "Vulnerable:\n" +
                "Runtime.getRuntime().exec(\"ping \" + parameter);\n\n" +
                "Secure:\n" +
                "ProcessBuilder pb = new ProcessBuilder(\"ping\", parameter);\n" +
                "pb.start();";
    }

    @Override
    public void visit(MethodCallExpr n, Void arg) {
        super.visit(n, arg);

        String methodName = n.getNameAsString();
        if (methodName.equals("exec")) {
            if (n.getArguments().size() > 0) {
                Expression cmdExpr = n.getArgument(0);
                if (isDynamicExpression(cmdExpr)) {
                    int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                    findings.add(new ScannerFinding(
                            id(),
                            "Potential Command Injection: Process execution string constructed dynamically via concatenation.",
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
    public void visit(ObjectCreationExpr n, Void arg) {
        super.visit(n, arg);

        String typeName = n.getType().getNameAsString();
        if (typeName.equals("ProcessBuilder")) {
            if (n.getArguments().size() > 0) {
                for (Expression expr : n.getArguments()) {
                    if (isDynamicExpression(expr) || isVariableOrMethodCall(expr)) {
                        int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                        findings.add(new ScannerFinding(
                                id(),
                                "Potential Command Injection: ProcessBuilder constructed with dynamic arguments.",
                                severity(),
                                currentFile.getAbsolutePath().replace("\\", "/"),
                                line,
                                line,
                                remediation()
                        ));
                        break;
                    }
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
