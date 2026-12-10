package com.lucaspmalvestiti.queroisso.account;

import java.time.Instant;
import java.util.UUID;

public class ConsumerAccountResponse {

    private final UUID id;
    private final String email;
    private final Instant createdAt;

    public ConsumerAccountResponse(UUID id, String email, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
