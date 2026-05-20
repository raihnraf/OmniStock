package com.omnistock.shared.dto;

public record TokenPair(
    String accessToken,
    String refreshToken
) {
}
