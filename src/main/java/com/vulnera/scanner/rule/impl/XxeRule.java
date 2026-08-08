package com.vulnera.scanner.rule.impl;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.vulnera.scanner.model.ScannerFinding;
import com.vulnera.scanner.rule.BaseVisitorRule;

import java.util.List;

public class XxeRule extends BaseVisitorRule {

    @Override
    public String id() {
        return "OWASP-XXE-03";
    }

    @Override
    public String name() {
        return "XML External Entity (XXE) Vulnerability";
    }

    @Override
    public String severity() {
        return "HIGH";
    }

    @Override
    public String description() {
        return "Detects XML parser factories instantiated without explicit security properties to disable external entity resolution, enabling XXE.";
    }

    @Override
    public String owasp() {
        return "A05:2021-Security Misconfiguration";
    }

    @Override
    public String cwe() {
        return "CWE-611";
    }

    @Override
    public String remediation() {
        return "Explicitly disable DTDs or external entities on the XML parser factory. For DocumentBuilderFactory, set: dbf.setFeature(\"http://apache.org/xml/features/disallow-doctype-decl\", true);";
    }

    @Override
    public String examples() {
        return "Vulnerable:\n" +
                "DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();\n" +
                "DocumentBuilder db = dbf.newDocumentBuilder();\n\n" +
                "Secure:\n" +
                "DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();\n" +
                "dbf.setFeature(\"http://apache.org/xml/features/disallow-doctype-decl\", true);\n" +
                "DocumentBuilder db = dbf.newDocumentBuilder();";
    }

    @Override
    public void visit(MethodCallExpr n, Void arg) {
        super.visit(n, arg);

        String scopeName = n.getScope().map(s -> s.toString()).orElse("");
        String methodName = n.getNameAsString();

        if (methodName.equals("newInstance") || methodName.equals("newFactory")) {
            if (scopeName.equals("DocumentBuilderFactory") || scopeName.equals("SAXParserFactory") || scopeName.equals("XMLInputFactory")) {
                boolean hasSecuredFeature = false;
                MethodDeclaration parentMethod = n.findAncestor(MethodDeclaration.class).orElse(null);
                if (parentMethod != null) {
                    List<MethodCallExpr> calls = parentMethod.findAll(MethodCallExpr.class);
                    for (MethodCallExpr call : calls) {
                        String callName = call.getNameAsString();
                        if (callName.equals("setFeature") || callName.equals("setProperty")) {
                            if (call.getArguments().size() > 0) {
                                String arg0 = call.getArgument(0).toString();
                                if (arg0.contains("disallow-doctype-decl") || arg0.contains("external-general-entities") || arg0.contains("SUPPORT_DTD")) {
                                    hasSecuredFeature = true;
                                    break;
                                }
                            }
                        }
                    }
                }

                if (!hasSecuredFeature) {
                    int line = n.getBegin().map(pos -> pos.line).orElse(-1);
                    findings.add(new ScannerFinding(
                            id(),
                            "XML parser initialized without disabling external entities (XXE risk).",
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
}
