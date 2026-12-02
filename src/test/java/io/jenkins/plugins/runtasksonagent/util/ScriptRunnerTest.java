package io.jenkins.plugins.runtasksonagent.util;

import static io.jenkins.plugins.runtasksonagent.TestSupport.localContext;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

@DisabledOnOs(value = OS.WINDOWS, disabledReason = "the script uses sh")
class ScriptRunnerTest {

    @TempDir
    Path workspace;

    @AfterEach
    void restoreTimeout() {
        ScriptRunner.timeout = Duration.ofMinutes(60);
    }

    @Test
    void scriptThatRunsTooLongIsKilled() throws Exception {
        ScriptRunner.timeout = Duration.ofSeconds(1);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        long start = System.nanoTime();

        int exitCode = ScriptRunner.run(localContext(workspace, out), "sleep 60; touch late");

        assertNotEquals(0, exitCode);
        assertTrue(Duration.ofNanos(System.nanoTime() - start).toSeconds() < 30, "the script was not killed");
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("Timeout after"), out::toString);
        assertFalse(Files.exists(workspace.resolve("late")));
    }
}
