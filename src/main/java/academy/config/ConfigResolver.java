package academy.config;

import academy.Application;
import academy.model.Affine;
import academy.model.Func;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import picocli.CommandLine;

public class ConfigResolver {
    private static final ObjectMapper mapper = new ObjectMapper();

    public Parameters resolve(Application app) throws IOException {
        var parseResult = app.getSpec().commandLine().getParseResult();

        int width = app.getWidth();
        int height = app.getHeight();
        long seed = app.getSeed();
        long iterationCount = app.getIterationCount();
        String outputPath = app.getOutputPath();
        int threads = app.getThreads();
        List<Affine> affines = ArgsParser.parseAffineParams(app.getAffineParamsStr());
        List<Func> functions = ArgsParser.parseFunctions(app.getFunctionsStr());
        double gamma = app.getGamma();
        boolean gammaCorrection = app.isGammaCorrection();
        int symmetryLevel = app.getSymmetryLevel();

        FlameConfig jsonConfig = null;
        if (app.getConfigPath() != null) {
            jsonConfig = mapper.readValue(app.getConfigPath(), FlameConfig.class);
        }
        if (!hasMatched(parseResult, "-w", "--width") && jsonConfig != null && jsonConfig.size() != null) {
            width = jsonConfig.size().width();
        }
        if (!hasMatched(parseResult, "-h", "--height") && jsonConfig != null && jsonConfig.size() != null) {
            height = jsonConfig.size().height();
        }
        if (!hasMatched(parseResult, "--seed") && jsonConfig != null && jsonConfig.seed() != null) {
            seed = jsonConfig.seed();
        }
        if (!hasMatched(parseResult, "-i", "--iteration-count")
                && jsonConfig != null
                && jsonConfig.iterationCount() != null) {
            iterationCount = jsonConfig.iterationCount();
        }
        if (!hasMatched(parseResult, "-o", "--output-path") && jsonConfig != null && jsonConfig.outputPath() != null) {
            outputPath = jsonConfig.outputPath();
        }
        if (!hasMatched(parseResult, "-t", "--threads") && jsonConfig != null && jsonConfig.threads() != null) {
            threads = jsonConfig.threads();
        }
        if (!hasMatched(parseResult, "-ap", "--affine-params")
                && jsonConfig != null
                && jsonConfig.affineParams() != null) {
            affines = jsonConfig.affineParams();
        }
        if (!hasMatched(parseResult, "-f", "--functions") && jsonConfig != null && jsonConfig.functions() != null) {
            functions = jsonConfig.functions();
        }
        if (!hasMatched(parseResult, "--gamma") && jsonConfig != null && jsonConfig.gamma() != null) {
            gamma = jsonConfig.gamma();
        }
        if (!hasMatched(parseResult, "-g", "--gamma-correction")
                && jsonConfig != null
                && jsonConfig.gammaCorrection() != null) {
            gammaCorrection = jsonConfig.gammaCorrection();
        }
        if (!hasMatched(parseResult, "-s", "--symmetry-level")
                && jsonConfig != null
                && jsonConfig.symmetryLevel() != null) {
            symmetryLevel = jsonConfig.symmetryLevel();
        }

        if (affines.isEmpty() || functions.isEmpty()) {
            functions = List.of(new Func("linear", 1.0), new Func("swirl", 1.0), new Func("spherical", 0.8));
            affines = List.of(
                    new Affine(0.5, 0.0, 0.0, 0.0, 0.5, 0.0),
                    new Affine(0.6, 0.3, 0.0, -0.3, 0.6, 0.4),
                    new Affine(0.4, -0.2, 0.0, 0.2, 0.4, -0.6));
        }

        if (affines.size() != functions.size() || affines.isEmpty()) {
            throw new IllegalArgumentException(
                    "Количество аффинных преобразований и функций должно совпадать и быть >0");
        }

        if (width <= 0
                || height <= 0
                || iterationCount < 100
                || threads < 1
                || outputPath == null
                || outputPath.isBlank()) {
            throw new IllegalArgumentException("Некорректные параметры генерации");
        }

        if (symmetryLevel < 1) symmetryLevel = 1;

        return new Parameters(
                width,
                height,
                seed,
                iterationCount,
                outputPath,
                threads,
                List.copyOf(affines),
                List.copyOf(functions),
                gamma,
                gammaCorrection,
                symmetryLevel);
    }

    private boolean hasMatched(CommandLine.ParseResult pr, String... names) {
        for (String name : names) {
            if (pr.hasMatchedOption(name)) return true;
        }
        return false;
    }
}
