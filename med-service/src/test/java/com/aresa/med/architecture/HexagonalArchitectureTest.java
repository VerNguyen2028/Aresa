package com.aresa.med.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Bảo vệ ranh giới Hexagonal bằng cách quét import trong mã nguồn (không cần thư viện ngoài):
 * - domain: Java thuần, không biết Spring/JPA/Lombok/adapter/application.
 * - application: chỉ được dùng Spring ở mức chú thích @Service/@Transactional; không biết JPA/web/adapter.
 * - adapter không được phụ thuộc lẫn nhau (web không gọi persistence và ngược lại).
 */
class HexagonalArchitectureTest {

    private static final Path ROOT = Path.of("src/main/java/com/aresa/med");

    @Test
    void domainIsPlainJava() throws IOException {
        assertNoImports("domain", List.of("org.springframework", "jakarta.", "lombok", "org.hibernate",
                "com.aresa.med.application", "com.aresa.med.adapter", "com.fasterxml", "io.swagger"));
    }

    @Test
    void applicationDependsOnlyOnDomainAndPorts() throws IOException {
        assertNoImports("application", List.of("jakarta.", "lombok", "org.hibernate", "org.springframework.web",
                "org.springframework.data", "org.springframework.http", "com.aresa.med.adapter", "io.swagger"));
    }

    @Test
    void webAdapterDoesNotTouchPersistence() throws IOException {
        assertNoImports("adapter/in", List.of("com.aresa.med.adapter.out", "jakarta.persistence",
                "org.springframework.data"));
    }

    @Test
    void persistenceAdapterDoesNotTouchWeb() throws IOException {
        assertNoImports("adapter/out", List.of("com.aresa.med.adapter.in", "org.springframework.web",
                "org.springframework.http"));
    }

    private static void assertNoImports(String folder, List<String> forbidden) throws IOException {
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(ROOT.resolve(folder))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                for (String line : Files.readAllLines(file)) {
                    String trimmed = line.trim();
                    if (!trimmed.startsWith("import ")) {
                        continue;
                    }
                    for (String prefix : forbidden) {
                        if (trimmed.startsWith("import " + prefix) || trimmed.startsWith("import static " + prefix)) {
                            violations.add(file + " -> " + trimmed);
                        }
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), "Vi phạm ranh giới Hexagonal:\n" + String.join("\n", violations));
    }
}
