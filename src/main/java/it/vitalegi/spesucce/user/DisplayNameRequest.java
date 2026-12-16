package it.vitalegi.spesucce.user;

import jakarta.validation.constraints.Size;

/** Nuovo nome visualizzato: vuoto o null = torna allo username di Cognito; spazi iniziali e finali rimossi. */
public record DisplayNameRequest(@Size(max = 100) String displayName) {
}
