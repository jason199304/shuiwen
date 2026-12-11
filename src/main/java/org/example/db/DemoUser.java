package org.example.db;

import java.time.LocalDateTime;

public record DemoUser(
        Long id,
        String username,
        String email,
        String status,
        LocalDateTime lastSyncAt,
        LocalDateTime createdAt
) {
}
