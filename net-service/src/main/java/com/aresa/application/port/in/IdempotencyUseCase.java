package com.aresa.application.port.in;

import java.util.function.Supplier;

public interface IdempotencyUseCase {
    <T> T execute(String principalId, String action, String target, String key,
                  String requestHash, Class<T> type, Supplier<T> command);
}