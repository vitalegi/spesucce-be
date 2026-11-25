package it.vitalegi.spesucce.board;

import lombok.Data;

import java.time.OffsetDateTime;

/** Board vista da un utente, con il suo ruolo. */
@Data
public class BoardView {
    private Long id;
    private String name;
    private String currency;
    private BoardRole role;
    private OffsetDateTime createdAt;
}
