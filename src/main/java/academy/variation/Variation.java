package academy.variation;

@FunctionalInterface
public interface Variation {
    double[] apply(double x, double y, double weight);
}
