package com.example.settlement.domain.port.out;

import java.util.Optional;

public interface IdempotencyStore {
    boolean seen(String key);
    void remember(String key, String response);
    Optional<String> getResponse(String key);
}
