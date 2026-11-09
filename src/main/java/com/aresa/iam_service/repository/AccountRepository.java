//package com.aresa.iam_service.repository;
//
//import com.aresa.iam_service.entity.Account;
//import org.springframework.stereotype.Repository;
//import org.springframework.jdbc.core.JdbcTemplate;
//import java.util.Optional;
//import java.util.UUID;
//
//@Repository
//public class AccountRepository {
//    private final JdbcTemplate jdbc;
//
//    public AccountRepository(JdbcTemplate jdbc) {
//        this.jdbc = jdbc;
//    }
//
//    public Account create(String issuer, String subject, String email, boolean verified, String displayName, boolean localCredential, String policyVersion) {
//        lockEmail();
//        String id = UUID.randomUUID().toString();
//        jdbc.update("INSERT INTO iam.account")
//
//    }
//}