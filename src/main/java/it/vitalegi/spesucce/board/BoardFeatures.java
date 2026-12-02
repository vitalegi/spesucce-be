package it.vitalegi.spesucce.board;

/**
 * Funzionalita' opzionali di una board. Movimenti, ricorrenze e trasferimenti sono sempre attivi.
 *
 * @param goals obiettivi di spesa e ripartizione tra account
 */
public record BoardFeatures(Boolean goals) {

    public static final BoardFeatures ALL = new BoardFeatures(true);

    public boolean goalsEnabled() {
        return goals == null || goals;
    }
}
