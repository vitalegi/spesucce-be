package it.vitalegi.spesucce.csv;

import java.math.BigDecimal;

/**
 * Importi nei formati dei file importati: "1250.15" oppure all'italiana "1.250,15 €" (se c'e' una virgola, i punti
 * sono separatori delle migliaia). Al massimo 6 decimali.
 */
public final class Amounts {

    private Amounts() {
    }

    public static BigDecimal parse(String value) {
        String text = value == null ? "" : value.replace("€", "").replace(' ', ' ').replace(" ", "").trim();
        if (text.contains(",")) {
            text = text.replace(".", "").replace(',', '.');
        }
        try {
            BigDecimal amount = new BigDecimal(text);
            if (amount.stripTrailingZeros().scale() > 6) {
                throw new IllegalArgumentException("Importo con piu' di 6 decimali: " + value);
            }
            return amount;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Importo non valido: " + value);
        }
    }

    /** Importo senza zeri finali e senza notazione esponenziale. */
    public static String format(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
