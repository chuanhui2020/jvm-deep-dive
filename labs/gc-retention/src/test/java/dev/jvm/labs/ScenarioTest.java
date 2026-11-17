package dev.jvm.labs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScenarioTest {
    @TempDir
    Path temporary;

    @ParameterizedTest
    @CsvSource({
            "32, 64, 32, 2048",
            "128, 64, 128, 8192",
            "129, 64, 128, 8192",
            "2048, 64, 128, 8192",
            "5000, 3, 2730, 8190"
    })
    void fixedScenarioBoundsRetainedPayload(int steps, int blockKiB, int expectedBlocks,
                                           int expectedPayloadKiB) throws Exception {
        Result result = run(new String[] {
                "fixed", Integer.toString(steps), Integer.toString(blockKiB), "0"
        });
        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("mode=fixed"), result.output());
        assertTrue(result.output().contains("status=completed"), result.output());
        assertFalse(result.output().contains("caught=java.lang.OutOfMemoryError"), result.output());
        assertTrue(result.output().lines().anyMatch(
                line -> line.equals("retainedPayloadKiB=" + expectedPayloadKiB)), result.output());
        int[] retainedBlocks = result.output().lines()
                .filter(line -> line.startsWith("retainedBlocks="))
                .mapToInt(line -> Integer.parseInt(line.substring("retainedBlocks=".length())))
                .toArray();
        assertTrue(retainedBlocks.length > 0, result.output());
        for (int count : retainedBlocks) {
            assertTrue(count > 0 && count <= expectedBlocks, result.output());
        }
    }

    @Test
    void faultScenarioRetainsMoreThanTheFixedCapacityWithoutRequiringOom() throws Exception {
        Result result = run(new String[] {"fault", "129", "64", "0"});
        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("mode=fault"), result.output());
        assertTrue(result.output().contains("status=completed"), result.output());
        assertFalse(result.output().contains("caught=java.lang.OutOfMemoryError"), result.output());
        assertTrue(result.output().lines().anyMatch(
                line -> line.equals("retainedPayloadKiB=8256")), result.output());
    }

    @Test
    void rejectsAnUnknownMode() throws Exception {
        Result result = run(new String[] {"invalid"});
        assertNotEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("IllegalArgumentException"), result.output());
    }

    private Result run(String[] arguments) throws Exception {
        var command = new ArrayList<String>();
        String executable = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        command.add(Path.of(System.getProperty("java.home"), "bin", executable).toString());
        command.add("-Xms32m");
        command.add("-Xmx32m");
        command.add("-XX:+UseG1GC");
        command.add("-cp");
        command.add(Path.of("target/classes").toAbsolutePath().toString());
        command.add("dev.jvm.labs.RetentionLeakDemo");
        Collections.addAll(command, arguments);
        Path log = Files.createTempFile(temporary, "scenario-", ".log");
        var builder = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile());
        builder.environment().remove("JAVA_TOOL_OPTIONS");
        builder.environment().remove("JDK_JAVA_OPTIONS");
        builder.environment().remove("_JAVA_OPTIONS");
        Process process = builder.start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS), "Scenario timed out");
            return new Result(process.exitValue(), Files.readString(log));
        } finally {
            process.destroyForcibly();
        }
    }

    private record Result(int exitCode, String output) {
    }
}
