package academy;

import static org.junit.jupiter.api.Assertions.*;

import academy.config.ConfigResolver;
import academy.config.Parameters;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class ConfigResolverTest {

    @TempDir
    Path tempDir;

    private ConfigResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new ConfigResolver();
    }

    @Test
    void resolve_withCliParams_shouldWork() throws Exception {
        Application app = new Application();

        CommandLine cmd = new CommandLine(app);
        cmd.parseArgs(
                "-w",
                "800",
                "-h",
                "600",
                "--seed",
                "42",
                "-i",
                "10000",
                "-o",
                "test.png",
                "-t",
                "2",
                "-ap",
                "0.5,0,0,0,0.5,0/0.6,0.3,0,-0.3,0.6,0.4",
                "-f",
                "swirl:1.0,horseshoe:0.8",
                "--gamma",
                "2.2",
                "-g",
                "-s",
                "3");

        Parameters params = resolver.resolve(app);

        assertEquals(800, params.width());
        assertEquals(600, params.height());
        assertEquals(42L, params.seed());
        assertEquals(10000L, params.iterationCount());
        assertEquals("test.png", params.outputPath());
        assertEquals(2, params.threads());
        assertEquals(2, params.functions().size());
        assertEquals(2, params.affines().size());
        assertEquals(2.2, params.gamma());
        assertTrue(params.gammaCorrection());
        assertEquals(3, params.symmetryLevel());
    }

    @Test
    void resolve_withJsonConfig_shouldWork() throws Exception {
        String json =
                """
            {
                "size": {
                    "width": 400,
                    "height": 300
                },
                "iteration_count": 50000,
                "output_path": "json_output.png",
                "threads": 4,
                "seed": 123,
                "functions": [
                    {"name": "linear", "weight": 1.0},
                    {"name": "swirl", "weight": 0.5}
                ],
                "affine_params": [
                    {"a": 0.7, "b": 0.1, "c": 0.0, "d": -0.1, "e": 0.7, "f": 0.0},
                    {"a": 0.5, "b": 0.0, "c": 0.5, "d": 0.0, "e": 0.5, "f": 0.5}
                ],
                "gamma": 3.0,
                "gamma_correction": false,
                "symmetry_level": 2
            }
            """;

        File configFile = tempDir.resolve("config.json").toFile();
        Files.writeString(configFile.toPath(), json);

        Application app = new Application();
        CommandLine cmd = new CommandLine(app);
        cmd.parseArgs("--config", configFile.getAbsolutePath());

        Parameters params = resolver.resolve(app);

        assertEquals(400, params.width());
        assertEquals(300, params.height());
        assertEquals(50000L, params.iterationCount());
        assertEquals("json_output.png", params.outputPath());
        assertEquals(4, params.threads());
        assertEquals(123L, params.seed());
        assertEquals(2, params.functions().size());
        assertEquals(2, params.affines().size());
        assertEquals(3.0, params.gamma());
        assertFalse(params.gammaCorrection());
        assertEquals(2, params.symmetryLevel());
    }

    @Test
    void resolve_withNoParams_shouldUseDefaults() throws Exception {
        Application app = new Application();
        CommandLine cmd = new CommandLine(app);
        cmd.parseArgs();

        Parameters params = resolver.resolve(app);

        assertEquals(1920, params.width());
        assertEquals(1080, params.height());
        assertEquals(5L, params.seed());
        assertEquals(2500L, params.iterationCount());
        assertEquals("result.png", params.outputPath());
        assertEquals(1, params.threads());

        assertEquals(3, params.functions().size());
        assertEquals(3, params.affines().size());
    }

    @Test
    void resolve_withInvalidParams_shouldThrowException() {
        Application app = new Application();
        CommandLine cmd = new CommandLine(app);
        cmd.parseArgs("-w", "0");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> resolver.resolve(app));
        assertTrue(exception.getMessage().contains("Некорректные"));
    }

    @Test
    void resolve_withMismatchedCounts_shouldThrowException() {
        Application app = new Application();
        CommandLine cmd = new CommandLine(app);
        cmd.parseArgs(
                "-ap", "0.5,0,0,0,0.5,0/0.6,0.3,0,-0.3,0.6,0.4",
                "-f", "swirl:1.0");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> resolver.resolve(app));
        assertTrue(exception.getMessage().contains("совпадать"));
    }
}
