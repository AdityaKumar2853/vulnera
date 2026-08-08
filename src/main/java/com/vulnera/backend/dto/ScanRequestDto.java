package com.vulnera.backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

public class ScanRequestDto implements Serializable {

    @NotBlank(message = "Target directory path must not be blank")
    private String targetPath;

    public String getTargetPath() {
        return targetPath;
    }

    public void setTargetPath(String targetPath) {
        this.targetPath = targetPath;
    }
}
