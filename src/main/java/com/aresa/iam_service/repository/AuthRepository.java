//package com.aresa.iam_service.repository;
//
//import org.springframework.context.annotation.Profile;
//
//import org.springframework.stereotype.Repository;
//import org.springframework.jdbc.core.JdbcTemplate;
//import java.time.Instant;
//import java.time.Duration;
//import java.util.UUID;
//
//@Repository
////@Profile("!no-db")
//public class AuthRepository {
//    private final JdbcTemplate db;
//
//    public AuthRepository(JdbcTemplate db) {
//        this.db = db;
//    }
//
//    public record Flow(String id, String cookieHash, String stateHash, String nonce, String challenge, String redirect, String intent,
//                       String accountId, String sessionId, Long targetVersion, String newEmail, Instant created, Instant expires, Instant consumed) {}
//
//    public record Refresh(String id, String sessionId, String csrfHash, long generation, Instant expires, Instant revoked) {}
//
//    public record Registration(String id, String cookieHash, String issuer, String subject, String providerSession, String email, String emailVerified,
//                               String displayName, Instant expires, String accountId, Instant consumed) {}
//
////    public Flow createFlow(String cookie, String state, String nonce, String challenge, String redirect, String intent, String account,
////                           String session, Long target, String newEmail, Duration ttl) {
////        String id = UUID.randomUUID().toString();
////        Instant now = Instant.now();
////        db.update("")
////    }
//
//
//}
