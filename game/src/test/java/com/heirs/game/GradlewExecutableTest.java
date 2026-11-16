package com.heirs.game;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Регрессия D-003: на POSIX-системах gradlew должен быть исполняемым, иначе CI Ubuntu
 * падает с Permission denied ещё до запуска Gradle. На Windows проверка неприменима.
 */
class GradlewExecutableTest {

    @Test
    void gradlew_isExecutable_onPosix() {
        Assumptions.assumeTrue(File.separatorChar == '/', "проверка только для POSIX");

        Path gradlew = Path.of("..", "gradlew");

        assertTrue(Files.isRegularFile(gradlew), "не найден gradlew: " + gradlew.toAbsolutePath());
        assertTrue(Files.isExecutable(gradlew), "gradlew должен быть исполняемым: " + gradlew.toAbsolutePath());
    }
}
