package com.vulnera.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;

public class CloneRequestDto implements Serializable {

    @NotBlank(message = "Git clone URL must not be blank")
    @Pattern(regexp = "^(https?://.*|git@.*)$", message = "Must be a valid HTTP/HTTPS or SSH Git clone URL")
    private String gitUrl;

    public String getGitUrl() {
        return gitUrl;
    }

    public void setGitUrl(String gitUrl) {
        this.gitUrl = gitUrl;
    }
}
