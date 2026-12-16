package it.vitalegi.spesucce.user;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class AppUser {
    private Long id;
    private String sub;
    private String username;
    private String displayName;
    private OffsetDateTime createdAt;
}
