package academy;

import academy.config.ConfigResolver;
import academy.config.Parameters;
import academy.renderer.Renderer;
import java.io.File;
import java.util.concurrent.Callable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

@Command(
        name = "flame",
        mixinStandardHelpOptions = true,
        version = "2.1",
        description = "Генерация фрактального пламени")
public class Application implements Callable<Integer> {
    private static final Logger log = LoggerFactory.getLogger(Application.class);

    @Spec
    CommandLine.Model.CommandSpec spec;

    @Option(
            names = {"-w", "--width"},
            defaultValue = "1920",
            description = "Ширина изображения")
    private int width = 1920;

    @Option(
            names = {"-h", "--height"},
            defaultValue = "1080",
            description = "Высота изображения")
    private int height = 1080;

    @Option(
            names = {"--seed"},
            defaultValue = "5",
            description = "Сид генератора")
    private long seed = 5L;

    @Option(
            names = {"-i", "--iteration-count"},
            defaultValue = "2500",
            description = "Количество итераций ")
    private long iterationCount = 2500L;

    @Option(
            names = {"-o", "--output-path"},
            defaultValue = "result.png",
            description = "Путь к PNG")
    private String outputPath = "result.png";

    @Option(
            names = {"-t", "--threads"},
            defaultValue = "1",
            description = "Количество потоков")
    private int threads = 1;

    @Option(
            names = {"-ap", "--affine-params"},
            description = "Аффинные параметры")
    private String affineParamsStr;

    @Option(
            names = {"-f", "--functions"},
            description = "Функции")
    private String functionsStr;

    @Option(
            names = {"-c", "--config"},
            description = "Путь к JSON-конфигу")
    private File configPath;

    @Option(
            names = {"--gamma"},
            defaultValue = "4.0",
            description = "Значение гаммы для коррекции")
    private double gamma = 4.0;

    @Option(
            names = {"-g", "--gamma-correction"},
            description = "Включить логарифмическую гамма-коррекцию")
    private boolean gammaCorrection = false;

    @Option(
            names = {"-s", "--symmetry-level"},
            defaultValue = "1",
            description = "Уровень симметрии")
    private int symmetryLevel = 1;

    @Override
    public Integer call() {
        long start = System.nanoTime();
        try {
            Parameters params = new ConfigResolver().resolve(this);
            new Renderer(params).generate();
        } catch (Exception e) {
            log.error("Ошибка: {}", e.getMessage(), e);
            return 1;
        }
        long timeMs = (System.nanoTime() - start) / 1_000_000;
        log.info("Генерация завершена за {} мс ({} потоков), файл: {}", timeMs, threads, outputPath);
        return 0;
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new Application())
                .setUnmatchedArgumentsAllowed(true)
                .execute(args);
        System.exit(exitCode);
    }

    public CommandLine.Model.CommandSpec getSpec() {
        return spec;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public long getSeed() {
        return seed;
    }

    public long getIterationCount() {
        return iterationCount;
    }

    public String getOutputPath() {
        return outputPath;
    }

    public int getThreads() {
        return threads;
    }

    public String getAffineParamsStr() {
        return affineParamsStr;
    }

    public String getFunctionsStr() {
        return functionsStr;
    }

    public File getConfigPath() {
        return configPath;
    }

    public double getGamma() {
        return gamma;
    }

    public boolean isGammaCorrection() {
        return gammaCorrection;
    }

    public int getSymmetryLevel() {
        return symmetryLevel;
    }
}
