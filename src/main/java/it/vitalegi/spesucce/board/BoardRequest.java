package it.vitalegi.spesucce.board;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Creazione/modifica di una board. {@code features} vale solo alla creazione (assenti = tutte abilitate); dopo si
 * cambiano con {@code PUT /boards/{id}/features}.
 */
public record BoardRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Pattern(regexp = "[A-Z]{3}", message = "codice valuta ISO 4217, es. EUR") String currency,
        BoardFeatures features) {

    public BoardFeatures featuresOrDefault() {
        return features == null ? BoardFeatures.ALL : features;
    }
}
