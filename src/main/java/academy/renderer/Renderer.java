package academy.renderer;

import academy.config.Parameters;
import academy.model.Affine;
import academy.model.Func;
import academy.model.Xform;
import academy.variation.Variation;
import academy.variation.VariationFactory;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Renderer {
    private static final Logger log = LoggerFactory.getLogger(Renderer.class);
    private static final long PRIME = 0x517cc1b727220a95L;
    private final Parameters params;

    public Renderer(Parameters params) {
        this.params = params;
    }

    public void generate() throws IOException, InterruptedException, ExecutionException {
        List<Xform> xforms = buildXforms();
        double totalWeight = xforms.stream().mapToDouble(Xform::density).sum();
        if (totalWeight <= 0) throw new IllegalArgumentException("Сумма весов функций = 0");

        long baseSeed = Double.doubleToLongBits(params.seed());
        AtomicLong progress = new AtomicLong(0);

        startProgressLogger(progress, params.iterationCount());

        Pixel[][] accumulator = createAccumulator();

        if (params.threads() == 1) {
            generateTrajectory(params.iterationCount(), baseSeed, xforms, totalWeight, accumulator, progress);
        } else {
            ExecutorService pool = Executors.newFixedThreadPool(params.threads());
            List<Future<Pixel[][]>> futures = new ArrayList<>();
            long itersPerThread = params.iterationCount() / params.threads();
            long extra = params.iterationCount() % params.threads();
            for (int t = 0; t < params.threads(); t++) {
                long iters = itersPerThread + (t < extra ? 1 : 0);
                long threadSeed = baseSeed ^ ((long) t * PRIME);
                futures.add(pool.submit(() -> {
                    Pixel[][] local = createAccumulator();
                    generateTrajectory(iters, threadSeed, xforms, totalWeight, local, progress);
                    return local;
                }));
            }
            for (Future<Pixel[][]> f : futures) {
                merge(accumulator, f.get());
            }
            pool.shutdown();
        }
        renderAndSave(accumulator);
    }

    private void startProgressLogger(AtomicLong progress, long total) {
        new Thread(() -> {
                    long lastPercent = -1;
                    while (true) {
                        long p = progress.get();
                        long percent = p * 100 / total;
                        if (percent > lastPercent) {
                            log.info("Прогресс: {}%", percent);
                            lastPercent = percent;
                        }
                        if (p >= total) {
                            log.info("Прогресс: 100%");
                            break;
                        }
                        try {
                            Thread.sleep(3000);
                        } catch (InterruptedException ignored) {
                        }
                    }
                })
                .start();
    }

    private List<Xform> buildXforms() {
        List<Xform> list = new ArrayList<>();
        for (int i = 0; i < params.functions().size(); i++) {
            Func f = params.functions().get(i);
            Affine a = params.affines().get(i);
            Variation var = VariationFactory.get(f.name());
            float hue = (float) i / Math.max(1, params.functions().size() - 1);
            int rgb = Color.HSBtoRGB(hue, 1.0f, 1.0f);
            double cr = ((rgb >> 16) & 255) / 255.0;
            double cg = ((rgb >> 8) & 255) / 255.0;
            double cb = (rgb & 255) / 255.0;
            list.add(new Xform(a, var, f.weight(), cr, cg, cb));
        }
        return list;
    }

    private void generateTrajectory(
            long iterations, long seed, List<Xform> xforms, double totalWeight, Pixel[][] accum, AtomicLong progress) {
        Random rnd = new Random(seed);
        double x = 0, y = 0;
        int ignore = 20;
        for (long it = 0; it < iterations; it++) {
            Xform xf = chooseXform(xforms, totalWeight, rnd);
            double nx = xf.affine().a() * x + xf.affine().b() * y + xf.affine().c();
            double ny = xf.affine().d() * x + xf.affine().e() * y + xf.affine().f();
            double[] v = xf.variation().apply(nx, ny, 1.0);
            x = v[0];
            y = v[1];

            if (it >= ignore) {
                int ix = (int) (params.width() / 2.0 + x * params.width() / 2.0);
                int iy = (int) (params.height() / 2.0 - y * params.height() / 2.0);

                plotPoint(ix, iy, xf.colorR(), xf.colorG(), xf.colorB(), accum);

                if (params.symmetryLevel() > 1) {
                    double cx = params.width() / 2.0;
                    double cy = params.height() / 2.0;
                    double dx = ix - cx;
                    double dy = iy - cy;
                    for (int k = 1; k < params.symmetryLevel(); k++) {
                        double angle = k * 2 * Math.PI / params.symmetryLevel();
                        double rx = dx * Math.cos(angle) - dy * Math.sin(angle) + cx;
                        double ry = dx * Math.sin(angle) + dy * Math.cos(angle) + cy;
                        plotPoint(
                                (int) Math.round(rx),
                                (int) Math.round(ry),
                                xf.colorR(),
                                xf.colorG(),
                                xf.colorB(),
                                accum);
                    }
                }
            }
            if ((it + 1) % 1_000_000 == 0) {
                progress.addAndGet(1_000_000);
            }
        }
        progress.addAndGet(iterations % 1_000_000);
    }

    private void plotPoint(int px, int py, double cr, double cg, double cb, Pixel[][] accum) {
        if (px >= 0 && px < params.width() && py >= 0 && py < params.height()) {
            Pixel p = accum[py][px];
            p.count++;
            p.r += cr;
            p.g += cg;
            p.b += cb;
        }
    }

    private Xform chooseXform(List<Xform> xforms, double totalWeight, Random rnd) {
        double val = rnd.nextDouble() * totalWeight;
        double sum = 0;
        for (Xform xf : xforms) {
            sum += xf.density();
            if (val <= sum) return xf;
        }
        return xforms.get(xforms.size() - 1);
    }

    private Pixel[][] createAccumulator() {
        Pixel[][] a = new Pixel[params.height()][params.width()];
        for (int y = 0; y < params.height(); y++) {
            for (int x = 0; x < params.width(); x++) {
                a[y][x] = new Pixel();
            }
        }
        return a;
    }

    private void merge(Pixel[][] target, Pixel[][] source) {
        for (int y = 0; y < params.height(); y++) {
            for (int x = 0; x < params.width(); x++) {
                Pixel s = source[y][x];
                if (s.count > 0) {
                    Pixel t = target[y][x];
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
