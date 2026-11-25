package it.vitalegi.spesucce.board;

import java.time.OffsetDateTime;

public record InviteDto(String token, OffsetDateTime expiresAt) {
}
