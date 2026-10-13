package com.aresa.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.aresa.entity.TargetType;
import com.aresa.exception.BadRequestException;

class TargetTypeParseTest {
    @Test void acceptsSfsNamesCaseInsensitively() {
        assertEquals(TargetType.USER, TargetType.parse("member"));
        assertEquals(TargetType.USER, TargetType.parse("MEMBER"));
        assertEquals(TargetType.COMPANY, TargetType.parse("company"));
        assertEquals(TargetType.COMPANY, TargetType.parse("COMPANY"));
    }

    @Test void keepsLegacyUserAlias() {
        assertEquals(TargetType.USER, TargetType.parse("USER"));
    }

    @Test void rejectsUnknownType() {
        assertThrows(BadRequestException.class, () -> TargetType.parse("page"));
        assertThrows(BadRequestException.class, () -> TargetType.parse(null));
    }
}
