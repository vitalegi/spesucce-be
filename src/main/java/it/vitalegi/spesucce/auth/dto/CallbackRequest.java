package it.vitalegi.spesucce.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record CallbackRequest(@NotBlank String code, @NotBlank String codeVerifier) {
}
