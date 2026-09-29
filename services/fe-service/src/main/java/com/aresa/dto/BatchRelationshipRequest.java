package com.aresa.dto;

import java.util.List;

/** FE asks NET once per candidate batch instead of one HTTP request per post. */
public record BatchRelationshipRequest(List<String> targetIds) {}
