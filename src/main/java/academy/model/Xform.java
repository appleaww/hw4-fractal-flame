package academy.model;
import academy.variation.Variation;

public record Xform(
    Affine affine,
    Variation variation,
    double density,
    double colorR,
    double colorG,
    double colorB
) {}
