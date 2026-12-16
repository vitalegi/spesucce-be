package it.vitalegi.spesucce.board;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.OffsetDateTime;

/** Board vista da un utente, con il suo ruolo. */
@Data
public class BoardView {
    private Long id;
    private String name;
    private String currency;
    private BoardRole role;
    /** colore scelto dall'utente per questa board (solo per lui), null = nessuno */
    private String color;
    private OffsetDateTime createdAt;
    @JsonIgnore
    private boolean goalsEnabled;

    public BoardFeatures getFeatures() {
        return new BoardFeatures(goalsEnabled);
    }
}
