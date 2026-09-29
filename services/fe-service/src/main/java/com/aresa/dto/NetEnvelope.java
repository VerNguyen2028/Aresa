package com.aresa.dto;

/** NET has a different envelope than FE; check success explicitly. */
@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
public record NetEnvelope<T>(boolean success, T data) {}
