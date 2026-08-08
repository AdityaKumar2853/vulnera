package com.vulnera.backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

public class LocalRegisterRequestDto implements Serializable {

    @NotBlank(message = "Local directory path must not be blank")
    private String sourcePath;

    public String getSourcePath() {
        return sourcePath;
    }

    public void setSourcePath(String sourcePath) {
        this.sourcePath = sourcePath;
    }
}
