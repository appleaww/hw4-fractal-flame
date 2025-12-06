package academy.variation;

import java.util.Map;

public final class VariationFactory {
    private static final Map<String, Variation> MAP = Map.of(
            "linear", (x, y, w) -> new double[] {x * w, y * w},
            "sinusoidal", (x, y, w) -> new double[] {Math.sin(x), Math.sin(y)},
            "spherical",
                    (x, y, w) -> {
                        double r2 = x * x + y * y + 1e-12;
                        double f = w / r2;
                        return new double[] {x * f, y * f};
                    },
            "swirl",
                    (x, y, w) -> {
                        double r2 = x * x + y * y;
                        double sin = Math.sin(r2);
                        double cos = Math.cos(r2);
                        return new double[] {x * sin - y * cos, x * cos + y * sin};
                    },
            "horseshoe",
                    (x, y, w) -> {
                        double r = Math.hypot(x, y);
                        if (r < 1e-12) return new double[] {0, 0};
                        double theta = Math.atan2(y, x);
                        return new double[] {r * Math.cos(2 * theta), r * Math.sin(2 * theta)};
                    },
            "handkerchief",
                    (x, y, w) -> {
                        double r = Math.hypot(x, y);
                        double theta = Math.atan2(y, x);
                        return new double[] {w * r * Math.sin(theta + r), w * r * Math.cos(theta - r)};
                    });

    private VariationFactory() {}

    public static Variation get(String name) {
        Variation v = MAP.get(name.toLowerCase());
        if (v == null) throw new IllegalArgumentException("Неизвестная вариация: " + name);
        return v;
    }
}
