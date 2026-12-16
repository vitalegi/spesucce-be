package it.vitalegi.spesucce.board;

import jakarta.validation.constraints.Pattern;

/**
 * Colore personale di una board: uno dei colori della palette di Tailwind, oppure null per nessun colore.
 */
public record BoardColorRequest(
        @Pattern(regexp = "red|orange|amber|yellow|lime|green|emerald|teal|cyan|sky|blue|indigo|violet|purple|fuchsia|pink|rose",
                message = "Colore non disponibile")
        String color) {
}
