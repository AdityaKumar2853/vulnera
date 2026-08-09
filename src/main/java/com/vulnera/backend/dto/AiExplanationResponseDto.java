package com.vulnera.backend.dto;

import java.io.Serializable;

public class AiExplanationResponseDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private String explanation;
    private String risk;
    private String remediation;
    private String secureExample;
    private String owaspReference;

    public AiExplanationResponseDto() {}

    public AiExplanationResponseDto(String explanation, String risk, String remediation, String secureExample, String owaspReference) {
        this.explanation = explanation;
        this.risk = risk;
        this.remediation = remediation;
        this.secureExample = secureExample;
        this.owaspReference = owaspReference;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getRisk() {
        return risk;
    }

    public void setRisk(String risk) {
        this.risk = risk;
    }

    public String getRemediation() {
        return remediation;
    }

    public void setRemediation(String remediation) {
        this.remediation = remediation;
    }

    public String getSecureExample() {
        return secureExample;
    }

    public void setSecureExample(String secureExample) {
        this.secureExample = secureExample;
    }

    public String getOwaspReference() {
        return owaspReference;
    }

    public void setOwaspReference(String owaspReference) {
        this.owaspReference = owaspReference;
    }
}
