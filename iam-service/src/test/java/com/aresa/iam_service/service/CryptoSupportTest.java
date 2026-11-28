package com.aresa.iam_service.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CryptoSupportTest {

    @Test
    void s256MatchesRfc7636AppendixB() {
        assertThat(CryptoSupport.s256CodeChallenge("dBjftJeZ4CVP-mJ92K9N_WsxXR7xuQVTnSf3xGOm9gE"))
                .isEqualTo("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM");
    }

    @Test
    void randomTokenIsAValidPkceVerifierAndUnique() {
        String a = CryptoSupport.randomToken();
        String b = CryptoSupport.randomToken();
        assertThat(a).matches("[A-Za-z0-9_-]{43}").isNotEqualTo(b);
        assertThat(CryptoSupport.s256CodeChallenge(a)).hasSize(43);
    }

    @Test
    void rejectsShortVerifier() {
        assertThatThrownBy(() -> CryptoSupport.s256CodeChallenge("short")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constantEqualsHandlesNulls() {
        assertThat(CryptoSupport.constantEquals("a", "a")).isTrue();
        assertThat(CryptoSupport.constantEquals("a", "b")).isFalse();
        assertThat(CryptoSupport.constantEquals(null, "a")).isFalse();
    }
}
