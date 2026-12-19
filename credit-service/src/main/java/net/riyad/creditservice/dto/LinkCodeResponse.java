package net.riyad.creditservice.dto;

import java.time.Instant;

public record LinkCodeResponse(String code, Instant expiresAt, String instructions) {
}
