package it.vitalegi.spesucce.board;

import jakarta.validation.constraints.NotNull;

/**
 * Modifica delle funzionalita' di una board.
 *
 * @param goals           obiettivi abilitati
 * @param confirmDataLoss conferma esplicita della cancellazione dei dati della funzionalita' disabilitata
 */
public record BoardFeaturesRequest(@NotNull Boolean goals, Boolean confirmDataLoss) {

    public boolean confirmed() {
        return Boolean.TRUE.equals(confirmDataLoss);
    }
}
