package academy.renderer;

import academy.config.Parameters;
import academy.model.Affine;
import academy.model.Func;
import academy.model.Xform;
import academy.variation.Variation;
import academy.variation.VariationFactory;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressFBWarnings("DMI_RANDOM_USED_ONLY_ONCE")
public class Renderer {
    private static final Logger log = LoggerFactory.getLogger(Renderer.class);
    private final Parameters params;
    private static final int WARMUP_ITERATIONS = 20;

    public Renderer(Parameters params) {
        this.params = params;
    }

    public void generate() throws IOException, InterruptedException, ExecutionException {
        List<Xform> xforms = buildXforms();
        double totalWeight = xforms.stream().mapToDouble(Xform::density).sum();
        if (totalWeight <= 0) throw new IllegalArgumentException("Сумма весов функций = 0");

        AtomicLong progress = new AtomicLong(0);
        startProgressLogger(progress, params.iterationCount());

        Pixel[][] accumulator = createAccumulator();

        int threads = params.threads();

        if (threads == 1) {
            processSingleThread(accumulator, xforms, totalWeight, progress);
        } else {
            processMultiThread(accumulator, xforms, totalWeight, threads);
        }

        renderAndSave(accumulator);
    }

    private void processSingleThread(
            Pixel[][] accumulator, List<Xform> xforms, double totalWeight, AtomicLong progress) {
        Random random = new Random(params.seed());
        double x = random.nextDouble() * 2 - 1;
        double y = random.nextDouble() * 2 - 1;

        double[] coords = performWarmup(random, xforms, totalWeight, x, y);
        x = coords[0];
        y = coords[1];

        long progressInterval = Math.max(1, Math.min(1000, params.iterationCount() / 100));

        for (long i = 0; i < params.iterationCount(); i++) {
            Xform xform = selectXform(random, xforms, totalWeight);
            double[] xy = applyAffine(x, y, xform.affine());
            x = xy[0];
            y = xy[1];
            double[] v = xform.variation().apply(x, y, xform.density());
            x = v[0];
            y = v[1];

            for (int s = 0; s < params.symmetryLevel(); s++) {
                double angle = 2 * Math.PI * s / params.symmetryLevel();
                double sx = x * Math.cos(angle) - y * Math.sin(angle);
                double sy = x * Math.sin(angle) + y * Math.cos(angle);
                plot(accumulator, sx, sy, xform.colorR(), xform.colorG(), xform.colorB());
            }

            if ((i + 1) % progressInterval == 0) {
                progress.addAndGet(progressInterval);
            }
        }

        long remainder = params.iterationCount() % progressInterval;
        if (remainder > 0) {
            progress.addAndGet(remainder);
        }
    }

    private void processMultiThread(Pixel[][] accumulator, List<Xform> xforms, double totalWeight, int threads)
            throws InterruptedException, ExecutionException {
        int samples = threads;
        long iterationsPerSample = params.iterationCount() / samples;
        long remainder = params.iterationCount() % samples;

        log.info("Многопоточная генерация: {} сегментов, ~{} итераций на сегмент", samples, iterationsPerSample);

        Random random = new Random(params.seed());
        double x = random.nextDouble() * 2 - 1;
        double y = random.nextDouble() * 2 - 1;

        double[] coords = performWarmup(random, xforms, totalWeight, x, y);
        x = coords[0];
        y = coords[1];

        List<double[]> startPoints = new ArrayList<>();
        List<Long> skipCounts = new ArrayList<>();
        long cumulativeRandomCalls = 2L + WARMUP_ITERATIONS;
        startPoints.add(new double[] {x, y});
        skipCounts.add(cumulativeRandomCalls);

        long cumulativeIters = 0;
        for (int s = 1; s < samples; s++) {
            long currentIters = iterationsPerSample + (cumulativeIters < remainder ? 1 : 0);
            for (long i = 0; i < currentIters; i++) {
                Xform xform = selectXform(random, xforms, totalWeight);
                double[] xy = applyAffine(x, y, xform.affine());
                x = xy[0];
                y = xy[1];
                double[] v = xform.variation().apply(x, y, xform.density());
                x = v[0];
                y = v[1];
            }
            cumulativeRandomCalls += currentIters;
            cumulativeIters += currentIters;
            startPoints.add(new double[] {x, y});
            skipCounts.add(cumulativeRandomCalls);
        }

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Pixel[][]>> futures = new ArrayList<>();

        for (int s = 0; s < samples; s++) {
            final int sample = s;
            final long iters = iterationsPerSample + (sample < remainder ? 1 : 0);
            final double startX = startPoints.get(sample)[0];
            final double startY = startPoints.get(sample)[1];
            final long skips = skipCounts.get(sample);

            futures.add(pool.submit(() -> {
                Pixel[][] localAccum = createAccumulator();
                double localX = startX;
                double localY = startY;
                Random sampleRandom = new Random(params.seed());
                for (long k = 0; k < skips; k++) {
                    sampleRandom.nextDouble();
                }

                for (long i = 0; i < iters; i++) {
                    Xform xform = selectXform(sampleRandom, xforms, totalWeight);
                    double[] xy = applyAffine(localX, localY, xform.affine());
                    localX = xy[0];
                    localY = xy[1];
                    double[] v = xform.variation().apply(localX, localY, xform.density());
                    localX = v[0];
                    localY = v[1];

                    for (int sym = 0; sym < params.symmetryLevel(); sym++) {
                        double angle = 2 * Math.PI * sym / params.symmetryLevel();
                        double sx = localX * Math.cos(angle) - localY * Math.sin(angle);
                        double sy = localX * Math.sin(angle) + localY * Math.cos(angle);
                        plot(localAccum, sx, sy, xform.colorR(), xform.colorG(), xform.colorB());
                    }
                }
                return localAccum;
            }));
        }

        long mergeStart = System.nanoTime();
        for (Future<Pixel[][]> future : futures) {
            merge(accumulator, future.get());
        }
        long mergeTime = (System.nanoTime() - mergeStart) / 1_000_000;

        if (mergeTime > 100) {
            log.info("Время слияния результатов: {} мс", mergeTime);
        }

        pool.shutdown();
        if (!pool.awaitTermination(5, TimeUnit.MINUTES)) {
            log.warn("Пул потоков не завершился за 5 минут");
            pool.shutdownNow();
        }
    }

    private double[] performWarmup(
            Random random, List<Xform> xforms, double totalWeight, double startX, double startY) {
        double x = startX;
        double y = startY;
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            Xform xform = selectXform(random, xforms, totalWeight);
            double[] xy = applyAffine(x, y, xform.affine());
            x = xy[0];
            y = xy[1];
            double[] v = xform.variation().apply(x, y, xform.density());
            x = v[0];
            y = v[1];
        }
        return new double[] {x, y};
    }

    private void startProgressLogger(AtomicLong progress, long total) {
        Thread logger = new Thread(() -> {
            long lastPercent = -1;
            while (true) {
                long p = progress.get();
                long percent = p * 100 / total;
                if (percent > lastPercent && percent <= 100) {
                    lastPercent = percent;
                    log.info("Прогресс: {}%", percent);
                }
                if (p >= total) break;
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    break;
                }
            }
        });
        logger.setDaemon(true);
        logger.start();
    }

    private Pixel[][] createAccumulator() {
        Pixel[][] a = new Pixel[params.height()][];
        for (int y = 0; y < params.height(); y++) {
            a[y] = new Pixel[params.width()];
            for (int x = 0; x < params.width(); x++) {
                a[y][x] = new Pixel();
            }
        }
        return a;
    }

    private Xform selectXform(Random rand, List<Xform> xforms, double totalWeight) {
        double cum = rand.nextDouble() * totalWeight;
        double current = 0;
        for (Xform xf : xforms) {
            current += xf.density();
            if (cum < current) return xf;
        }
        return xforms.get(xforms.size() - 1);
    }

    private double[] applyAffine(double x, double y, Affine aff) {
        double nx = aff.a() * x + aff.b() * y + aff.c();
        double ny = aff.d() * x + aff.e() * y + aff.f();
        return new double[] {nx, ny};
    }

    private void plot(Pixel[][] accum, double x, double y, double r, double g, double b) {
        int px = (int) ((x + 1) * params.width() / 2);
        int py = (int) ((y + 1) * params.height() / 2);
        if (px >= 0 && px < params.width() && py >= 0 && py < params.height()) {
            Pixel p = accum[py][px];
            p.count++;
            p.r += r;
            p.g += g;
            p.b += b;
        }
    }

    private List<Xform> buildXforms() {
        Random rand = new Random(params.seed() ^ 0xdeadbeefL);
        List<Xform> xforms = new ArrayList<>(params.affines().size());
        for (int i = 0; i < params.affines().size(); i++) {
            Affine affine = params.affines().get(i);
            Func func = params.functions().get(i);
            Variation variation = VariationFactory.get(func.name());
            double density = func.weight();
            double colorR = rand.nextDouble();
            double colorG = rand.nextDouble();
            double colorB = rand.nextDouble();
            xforms.add(new Xform(affine, variation, density, colorR, colorG, colorB));
        }
        return xforms;
    }

    private void merge(Pixel[][] target, Pixel[][] source) {
        for (int y = 0; y < params.height(); y++) {
            Pixel[] targetRow = target[y];
            Pixel[] sourceRow = source[y];
            for (int x = 0; x < params.width(); x++) {
                Pixel s = sourceRow[x];
                if (s.count > 0) {
                    Pixel t = targetRow[x];
                    t.count += s.count;
                    t.r += s.r;
                    t.g += s.g;
                    t.b += s.b;
                }
            }
        }
    }

    private void renderAndSave(Pixel[][] accum) throws IOException {
        long maxCount = 0;
        for (Pixel[] row : accum) {
            for (Pixel p : row) {
                maxCount = Math.max(maxCount, p.count);
            }
        }

        BufferedImage img = new BufferedImage(params.width(), params.height(), BufferedImage.TYPE_INT_RGB);

        Graphics2D g2d = img.createGraphics();
        try {
            g2d.setColor(Color.BLACK);
            g2d.fillRect(0, 0, params.width(), params.height());
        } finally {
            g2d.dispose();
        }

        for (int y = 0; y < params.height(); y++) {
            for (int x = 0; x < params.width(); x++) {
                Pixel p = accum[y][x];
                if (p.count > 0) {
                    double ar = p.r / p.count;
                    double ag = p.g / p.count;
                    double ab = p.b / p.count;
                    double intensity;
                    if (params.gammaCorrection()) {
                        double logCount = Math.log(1 + p.count);
                        double logMax = Math.log(1 + maxCount);
                        intensity = Math.pow(logCount / logMax, 1.0 / params.gamma());
                    } else {
                        intensity = Math.pow(p.count / (double) maxCount, 1.0 / params.gamma());
                    }
                    int r = (int) Math.min(255, ar * intensity * 255);
                    int g = (int) Math.min(255, ag * intensity * 255);
                    int b = (int) Math.min(255, ab * intensity * 255);

                    r = Math.max(0, Math.min(255, r));
                    g = Math.max(0, Math.min(255, g));
                    b = Math.max(0, Math.min(255, b));

                    int rgb = (r << 16) | (g << 8) | b;
                    img.setRGB(x, y, rgb);
                }
            }
        }

        Path outputPath = Path.of(params.outputPath());

        Path parentDir = outputPath.getParent();
        if (parentDir != null && !Files.exists(parentDir)) {
            Files.createDirectories(parentDir);
        }

        if (!ImageIO.write(img, "png", outputPath.toFile())) {
            throw new IOException("No PNG writer found");
        }

        if (!Files.exists(outputPath) || Files.size(outputPath) == 0) {
            throw new IOException("Failed to write PNG file");
        }
    }
}
