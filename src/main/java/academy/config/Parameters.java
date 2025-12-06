package academy.config;

import academy.model.Affine;
import academy.model.Func;
import java.util.List;

public record Parameters(
        int width,
        int height,
        long seed,
        long iterationCount,
        String outputPath,
        int threads,
        List<Affine> affines,
        List<Func> functions,
        double gamma,
        boolean gammaCorrection,
        int symmetryLevel) {}
