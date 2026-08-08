package com.vulnera.backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

public class TokenRefreshRequestDto implements Serializable {

    @NotBlank(message = "Refresh token must not be blank")
    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
