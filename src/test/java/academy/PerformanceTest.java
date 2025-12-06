package academy;

import academy.config.Parameters;
import academy.model.Affine;
import academy.model.Func;
import academy.renderer.Renderer;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Disabled("Запускать только для тестирования производительности")
public class PerformanceTest {

    @TempDir
    Path tempDir;

    @Test
    void testPerformanceWithDifferentThreads() throws Exception {
        int[] threadCounts = {1, 2, 4, 8};
        long[] times = new long[threadCounts.length];

        for (int i = 0; i < threadCounts.length; i++) {
            int threads = threadCounts[i];

            List<Affine> affines = List.of(
                new Affine(0.5, 0.0, 0.0, 0.0, 0.5, 0.0),
                new Affine(0.6, 0.3, 0.0, -0.3, 0.6, 0.4)
            );

            List<Func> functions = List.of(
                new Func("linear", 1.0),
                new Func("swirl", 0.8)
            );

            String outputPath = tempDir.resolve("perf_" + threads + ".png").toString();

            Parameters params = new Parameters(
                400, 300,
                123L,
                200000,
                outputPath,
                threads,
                affines,
                functions,
                4.0,
                false,
                1
            );

            long start = System.currentTimeMillis();
            Renderer renderer = new Renderer(params);
            renderer.generate();
            long end = System.currentTimeMillis();

            times[i] = end - start;

            File outputFile = new File(outputPath);
            assertTrue(outputFile.exists());
            assertTrue(outputFile.length() > 0);
        }

        System.out.println("Итераций: 200000, Размер: 400x300");

        for (int i = 0; i < threadCounts.length; i++) {
            System.out.printf("Потоков: %d, Время: %d мс%n", threadCounts[i], times[i]);
        }

        for (int i = 1; i < threadCounts.length; i++) {
            double speedup = (double) times[0] / times[i];
            System.out.printf("Ускорение %d потоков: %.2fx%n", threadCounts[i], speedup);

            if (threadCounts[i] >= 2) {
                assertTrue(speedup > 1.2,
                    String.format("2+ потоков должны быть быстрее. Ускорение: %.2fx", speedup));
            }
        }
    }
}
