package com.omnistock.shared.dto;

public record LoginResponse(
    String accessToken,
    String refreshToken,
    long expiresIn
) {
}
