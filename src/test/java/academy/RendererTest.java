package academy;

import academy.config.Parameters;
import academy.model.Affine;
import academy.model.Func;
import academy.renderer.Renderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RendererTest {

    @TempDir
    Path tempDir;

    private Parameters testParams;
    private Renderer renderer;

    @BeforeEach
    void setUp() {
        List<Affine> affines = List.of(
            new Affine(0.5, 0.0, 0.0, 0.0, 0.5, 0.0),
            new Affine(0.6, 0.3, 0.0, -0.3, 0.6, 0.4)
        );

        List<Func> functions = List.of(
            new Func("linear", 1.0),
            new Func("swirl", 0.8)
        );

        String outputPath = tempDir.resolve("test_output.png").toString();

        testParams = new Parameters(
            200,
            150,
            5,
            10000,
            outputPath,
            1,
            affines,
            functions,
            4.0,
            false,
            1
        );

        renderer = new Renderer(testParams);
    }

    @Test
    void generate_shouldCreateImageFile() throws Exception {
        renderer.generate();

        File outputFile = new File(testParams.outputPath());
        assertTrue(outputFile.exists());
        assertTrue(outputFile.length() > 0);

        byte[] fileBytes = Files.readAllBytes(outputFile.toPath());
        assertTrue(fileBytes.length > 8);
        assertEquals((byte) 0x89, fileBytes[0]);
        assertEquals((byte) 'P', fileBytes[1]);
        assertEquals((byte) 'N', fileBytes[2]);
        assertEquals((byte) 'G', fileBytes[3]);
    }

    @Test
    void generate_withMultipleThreads_shouldWork() throws Exception {
        Parameters multiThreadParams = new Parameters(
            testParams.width(),
            testParams.height(),
            testParams.seed(),
            testParams.iterationCount(),
            tempDir.resolve("multi_thread.png").toString(),
            2,
            testParams.affines(),
            testParams.functions(),
            testParams.gamma(),
            testParams.gammaCorrection(),
            testParams.symmetryLevel()
        );

        Renderer multiThreadRenderer = new Renderer(multiThreadParams);
        multiThreadRenderer.generate();

        File outputFile = new File(multiThreadParams.outputPath());
        assertTrue(outputFile.exists());
        assertTrue(outputFile.length() > 0);
    }

    @Test
    void generate_withSymmetry_shouldWork() throws Exception {
        Parameters symmetryParams = new Parameters(
            testParams.width(),
            testParams.height(),
            testParams.seed(),
            testParams.iterationCount(),
            tempDir.resolve("symmetry.png").toString(),
            testParams.threads(),
            testParams.affines(),
            testParams.functions(),
            testParams.gamma(),
            testParams.gammaCorrection(),
            4
        );

        Renderer symmetryRenderer = new Renderer(symmetryParams);
        symmetryRenderer.generate();

        File outputFile = new File(symmetryParams.outputPath());
        assertTrue(outputFile.exists());
        assertTrue(outputFile.length() > 0);
    }

    @Test
    void generate_withGammaCorrection_shouldWork() throws Exception {
        Parameters gammaParams = new Parameters(
            testParams.width(),
            testParams.height(),
            testParams.seed(),
            testParams.iterationCount(),
            tempDir.resolve("gamma.png").toString(),
            testParams.threads(),
            testParams.affines(),
            testParams.functions(),
            2.2,
            true,
            testParams.symmetryLevel()
        );

        Renderer gammaRenderer = new Renderer(gammaParams);
        gammaRenderer.generate();

        File outputFile = new File(gammaParams.outputPath());
        assertTrue(outputFile.exists());
        assertTrue(outputFile.length() > 0);
    }

    @Test
    void generate_shouldThrowExceptionWhenTotalWeightZero() {
        List<Func> zeroWeightFunctions = List.of(
            new Func("linear", 0.0),
            new Func("swirl", 0.0)
        );

        Parameters invalidParams = new Parameters(
            testParams.width(),
            testParams.height(),
            testParams.seed(),
            testParams.iterationCount(),
            testParams.outputPath(),
            testParams.threads(),
            testParams.affines(),
            zeroWeightFunctions,
            testParams.gamma(),
            testParams.gammaCorrection(),
            testParams.symmetryLevel()
        );

        Renderer invalidRenderer = new Renderer(invalidParams);

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            invalidRenderer::generate
        );
        assertTrue(exception.getMessage().contains("Сумма весов"));
    }
}
