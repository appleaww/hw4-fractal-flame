package academy;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.config.Parameters;
import academy.model.Affine;
import academy.model.Func;
import academy.renderer.Renderer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class PerformanceTest {

    @TempDir
    Path tempDir;

    @Test
    void testPerformanceWithDifferentThreads() throws Exception {
        int[] threadCounts = {1, 2, 4, 8};
        long[] times = new long[threadCounts.length];
        Path[] paths = new Path[threadCounts.length];

        for (int i = 0; i < threadCounts.length; i++) {
            int threads = threadCounts[i];

            List<Affine> affines =
                    List.of(new Affine(0.5, 0.0, 0.0, 0.0, 0.5, 0.0), new Affine(0.6, 0.3, 0.0, -0.3, 0.6, 0.4));

            List<Func> functions = List.of(new Func("linear", 1.0), new Func("swirl", 0.8));

            String outputPath = tempDir.resolve("perf_" + threads + ".png").toString();

            Parameters params =
                    new Parameters(400, 300, 123L, 5000000, outputPath, threads, affines, functions, 4.0, false, 1);

            long start = System.currentTimeMillis();
            Renderer renderer = new Renderer(params);
            renderer.generate();
            long end = System.currentTimeMillis();

            times[i] = end - start;

            Path outputFile = Path.of(outputPath);
            paths[i] = outputFile;
            assertTrue(Files.exists(outputFile));
            assertTrue(Files.size(outputFile) > 0);
        }

        System.out.println("Итераций: 5000000, Размер: 400x300");

        for (int i = 0; i < threadCounts.length; i++) {
            System.out.printf("Потоков: %d, Время: %d мс%n", threadCounts[i], times[i]);
        }

        byte[] firstFile = Files.readAllBytes(paths[0]);

        for (int i = 1; i < threadCounts.length; i++) {
            double speedup = (double) times[0] / times[i];
            System.out.printf("Ускорение %d потоков: %.2fx%n", threadCounts[i], speedup);

            //            if (threadCounts[i] >= 2) {
            //                assertTrue(speedup > 1.2, String.format("2+ потоков должны быть быстрее. Ускорение:
            // %.2fx", speedup));
            //            }
            byte[] anotherContent = Files.readAllBytes(paths[i]);
            assertEquals(
                    firstFile.length,
                    anotherContent.length,
                    "Размеры файлов должны совпадать: " + firstFile.length + " != " + anotherContent.length);
            assertArrayEquals(firstFile, anotherContent, "File contents are not equal");
        }
    }
}
