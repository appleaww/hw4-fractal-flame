package academy.config;

import academy.model.Affine;
import academy.model.Func;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record FlameConfig(
        @JsonProperty("size") Size size,
        @JsonProperty("iteration_count") Long iterationCount,
        @JsonProperty("output_path") String outputPath,
        @JsonProperty("threads") Integer threads,
        @JsonProperty("seed") Long seed,
        @JsonProperty("functions") List<Func> functions,
        @JsonProperty("affine_params") List<Affine> affineParams,
        @JsonProperty("gamma") Double gamma,
        @JsonProperty("gamma_correction") Boolean gammaCorrection,
        @JsonProperty("symmetry_level") Integer symmetryLevel) {}
