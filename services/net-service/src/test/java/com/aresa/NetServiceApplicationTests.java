package com.aresa;

import java.net.InetSocketAddress;
import java.net.Socket;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.boot.test.context.SpringBootTest;

/** Cần PostgreSQL chạy sẵn (localhost:5432); không có DB thì bỏ qua thay vì làm hỏng build. */
@SpringBootTest
@EnabledIf("postgresReachable")
class NetServiceApplicationTests {

    static boolean postgresReachable() {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress("localhost", 5432), 500);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    void contextLoads() {
    }

}
