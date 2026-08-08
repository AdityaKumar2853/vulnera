package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

public class XmlInjectionRule extends BaseVisitorRule {

    @Override
    public String id() {
        return "OWASP-XMLI-01";
    }

    @Override
    public String name() {
        return "XML Injection via String Concatenation";
    }

    @Override
    public String severity() {
        return "MEDIUM";
    }

    @Override
    public String description() {
        return "Detects raw variables concatenated into XML syntax strings, leading to potential XML Injection.";
    }

    @Override
    public String owasp() {
        return "A03:2021-Injection";
    }

    @Override
    public String cwe() {
        return "CWE-91";
    }

    @Override
    public String remediation() {
        return "Use safe XML builders (e.g. DOM, SAX, or StAX) or escape user inputs before inserting them into XML templates.";
    }

    @Override
    public String examples() {
        return "Vulnerable:\n" +
                "String xml = \"<user><name>\" + username + \"</name></user>\";\n\n" +
                "Secure:\n" +
                "Element user = doc.createElement(\"user\");\n" +
                "Element name = doc.createElement(\"name\");\n" +
                "name.setTextContent(username);\n" +
                "user.appendChild(name);";
    }

    @Override
    public void visit(BinaryExpr n, Void arg) {
        super.visit(n, arg);

        if (n.getOperator() == BinaryExpr.Operator.PLUS) {
            Expression left = n.getLeft();
            Expression right = n.getRight();

            if (isXmlTemplateString(left) || isXmlTemplateString(right)) {
                if (isVariableOrMethodCall(left) || isVariableOrMethodCall(right)) {
                    int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                    findings.add(new ScannerFinding(
                            id(),
                            "Potential XML Injection: XML string constructed dynamically via concatenation.",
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

    private boolean isXmlTemplateString(Expression expr) {
        if (expr instanceof StringLiteralExpr) {
            String val = ((StringLiteralExpr) expr).getValue();
            return val.contains("<") || val.contains(">") || val.contains("xml");
        }
        if (expr instanceof BinaryExpr) {
            BinaryExpr be = (BinaryExpr) expr;
            if (be.getOperator() == BinaryExpr.Operator.PLUS) {
                return isXmlTemplateString(be.getLeft()) || isXmlTemplateString(be.getRight());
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

    private boolean isDynamicExpression(Expression expr) {
        if (expr instanceof BinaryExpr) {
            BinaryExpr be = (BinaryExpr) expr;
            if (be.getOperator() == BinaryExpr.Operator.PLUS) {
                return isVariableOrMethodCall(be.getLeft()) || isVariableOrMethodCall(be.getRight());
            }
        }
        return false;
    }
}
