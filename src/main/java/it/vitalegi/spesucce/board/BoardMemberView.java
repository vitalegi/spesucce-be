package it.vitalegi.spesucce.board;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class BoardMemberView {
    private Long userId;
    private String username;
    private String displayName;
    private BoardRole role;
    private OffsetDateTime joinedAt;
}
