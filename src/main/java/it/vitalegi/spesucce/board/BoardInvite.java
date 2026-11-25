package it.vitalegi.spesucce.board;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class BoardInvite {
    private Long id;
    private Long boardId;
    private String token;
    private OffsetDateTime expiresAt;
    private OffsetDateTime acceptedAt;
}
