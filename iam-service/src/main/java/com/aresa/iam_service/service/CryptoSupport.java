package com.aresa.iam_service.service;

import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.DirectDecrypter;
import com.nimbusds.jose.crypto.DirectEncrypter;

import java.security.SecureRandom;
import java.text.ParseException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;


public final class CryptoSupport {
    private static final SecureRandom RANDOM = new SecureRandom();
    private CryptoSupport() {}

    public static String randomToken() {
        byte[] value = new byte[32];
        RANDOM.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    public static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String s256CodeChallenge(String codeVerifier) {
        if (codeVerifier == null || !codeVerifier.matches("[A-Za-z0-9._~-]{43,128}")) {
            throw new IllegalArgumentException("PKCE code verifier must contain 43 to 128 unreserved ASCII characters");
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    public static String sealLogoutHint(String hint, String clientSecret) {
        try {
            JWEObject encrypted = new JWEObject(new JWEHeader(JWEAlgorithm.DIR, EncryptionMethod.A256GCM),
                    new Payload(hint));
            encrypted.encrypt(new DirectEncrypter(logoutKey(clientSecret)));
            return encrypted.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Cannot protect the Keycloak logout hint");
        }
    }

    public static String openLogoutHint(String ciphertext, String clientSecret) {
        try {
            JWEObject encrypted = JWEObject.parse(ciphertext);
            encrypted.decrypt(new DirectDecrypter(logoutKey(clientSecret)));
            return encrypted.getPayload().toString();
        } catch (JOSEException | ParseException e) {
            throw new IllegalStateException("Cannot read the Keycloak logout hint");
        }
    }

    private static byte[] logoutKey(String clientSecret) {
        if (clientSecret.isBlank()) throw new IllegalStateException("Missing Keycloak client secret");
        return HexFormat.of().parseHex(sha256("aresa/keycloak/logout-hint/v1:" + clientSecret));
    }

    public static boolean constantEquals(String a, String b) {
        return a != null && b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
