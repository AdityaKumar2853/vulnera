package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

public class SqlInjectionRule extends BaseVisitorRule {

    @Override
    public String getId() {
        return "OWASP-SQLI-01";
    }

    @Override
    public String getName() {
        return "SQL Injection via Concatenation";
    }

    @Override
    public String getDescription() {
        return "Detects variables concatenated directly into SQL execution parameters, creating injection vulnerabilities.";
    }

    @Override
    public String getSeverity() {
        return "HIGH";
    }

    @Override
    public void visit(MethodCallExpr n, Void arg) {
        super.visit(n, arg);

        String methodName = n.getNameAsString();
        if (methodName.equals("executeQuery") || methodName.equals("executeUpdate") || methodName.equals("execute")) {
            if (n.getArguments().size() > 0) {
                Expression sqlExpr = n.getArgument(0);
                if (isDynamicExpression(sqlExpr)) {
                    int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                    findings.add(new ScannerFinding(
                            getId(),
                            "Potential SQL Injection: Dynamic SQL query parameter constructed via concatenation.",
                            getSeverity(),
                            currentFile.getAbsolutePath().replace("\\", "/"),
                            line,
                            line,
                            "Verify that user inputs are parameterized. Instead of concatenating variables, use java.sql.PreparedStatement query parameter bindings (e.g. '?')."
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
