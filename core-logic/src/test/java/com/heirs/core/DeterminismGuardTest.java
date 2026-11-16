package com.heirs.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Архитектурный «сторож» (ТЗ, 4.3): в core-logic нельзя использовать недетерминированные API
 * и libGDX. Комментарии игнорируются. Тест читает исходники, поэтому запускается из папки модуля.
 */
class DeterminismGuardTest {

    private static final List<String> FORBIDDEN = List.of(
            "Math.random(", "new Random(", "java.util.Random", "ThreadLocalRandom", "SecureRandom",
            "System.currentTimeMillis", "System.nanoTime", "Instant.now", "LocalDateTime.now",
            "com.badlogic");

    @Test
    void coreLogicSources_doNotUseNondeterministicApisOrLibGdx() throws IOException {
        Path root = Path.of("src", "main", "java");
        assertTrue(Files.isDirectory(root), "тест должен запускаться из папки модуля core-logic");

        List<String> violations = new ArrayList<>();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
        assertTrue(!files.isEmpty(), "не найдено ни одного исходника");

        for (Path file : files) {
            int lineNo = 0;
            for (String line : Files.readAllLines(file)) {
                lineNo++;
                String t = line.trim();
                if (t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")) {
                    continue;                                       // комментарии и Javadoc
                }
                for (String bad : FORBIDDEN) {
                    if (line.contains(bad)) {
                        violations.add(file + ":" + lineNo + " uses '" + bad + "'");
                    }
                }
            }
        }
        assertEquals(List.of(), violations);
    }
}
