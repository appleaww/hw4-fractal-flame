package academy;

import academy.variation.Variation;
import academy.variation.VariationFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class VariationFactoryTest {

    @Test
    void get_shouldReturnVariationForValidName() {
        assertNotNull(VariationFactory.get("linear"));
        assertNotNull(VariationFactory.get("swirl"));
        assertNotNull(VariationFactory.get("spherical"));
        assertNotNull(VariationFactory.get("sinusoidal"));
        assertNotNull(VariationFactory.get("horseshoe"));
        assertNotNull(VariationFactory.get("handkerchief"));
    }

    @Test
    void get_shouldThrowExceptionForUnknownVariation() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> VariationFactory.get("unknown")
        );
        assertTrue(exception.getMessage().contains("Неизвестная вариация"));
    }

    @Test
    void linearVariation_shouldReturnSameCoordinates() {
        Variation linear = VariationFactory.get("linear");
        double[] result = linear.apply(2.0, 3.0, 1.0);
        assertArrayEquals(new double[]{2.0, 3.0}, result, 0.001);
    }

    @Test
    void linearVariation_withWeight_shouldScaleCoordinates() {
        Variation linear = VariationFactory.get("linear");
        double[] result = linear.apply(2.0, 3.0, 0.5);
        assertArrayEquals(new double[]{1.0, 1.5}, result, 0.001);
    }

    @Test
    void swirlVariation_shouldApplySwirlTransformation() {
        Variation swirl = VariationFactory.get("swirl");
        double[] result = swirl.apply(1.0, 0.0, 1.0);

        double expectedX = 1.0 * Math.sin(1.0) - 0.0 * Math.cos(1.0);
        double expectedY = 1.0 * Math.cos(1.0) + 0.0 * Math.sin(1.0);

        assertEquals(expectedX, result[0], 0.001);
        assertEquals(expectedY, result[1], 0.001);
    }

    @Test
    void sphericalVariation_shouldApplySphericalTransformation() {
        Variation spherical = VariationFactory.get("spherical");
        double[] result = spherical.apply(0.5, 0.5, 1.0);

        double r2 = 0.5 * 0.5 + 0.5 * 0.5 + 1e-12;
        double f = 1.0 / r2;

        assertEquals(0.5 * f, result[0], 0.001);
        assertEquals(0.5 * f, result[1], 0.001);
    }

    @Test
    void sinusoidalVariation_shouldApplySinusoidalTransformation() {
        Variation sinusoidal = VariationFactory.get("sinusoidal");
        double[] result = sinusoidal.apply(Math.PI / 2, 0.0, 1.0);

        assertEquals(Math.sin(Math.PI / 2), result[0], 0.001);
        assertEquals(Math.sin(0.0), result[1], 0.001);
    }

    @Test
    void horseshoeVariation_shouldApplyHorseshoeTransformation() {
        Variation horseshoe = VariationFactory.get("horseshoe");
        double[] result = horseshoe.apply(1.0, 0.0, 1.0);

        double r = Math.hypot(1.0, 0.0);
        double theta = Math.atan2(0.0, 1.0); // 0

        assertEquals(r * Math.cos(2 * theta), result[0], 0.001);
        assertEquals(r * Math.sin(2 * theta), result[1], 0.001);
    }

    @Test
    void handkerchiefVariation_shouldApplyHandkerchiefTransformation() {
        Variation handkerchief = VariationFactory.get("handkerchief");
        double[] result = handkerchief.apply(1.0, 0.0, 1.0);

        double r = Math.hypot(1.0, 0.0);
        double theta = Math.atan2(0.0, 1.0);

        double expectedX = r * Math.sin(theta + r);
        double expectedY = r * Math.cos(theta - r);

        assertEquals(expectedX, result[0], 0.001);
        assertEquals(expectedY, result[1], 0.001);
    }

    @Test
    void sphericalVariation_withZeroInput_shouldHandleGracefully() {
        Variation spherical = VariationFactory.get("spherical");
        double[] result = spherical.apply(0.0, 0.0, 1.0);
        assertNotNull(result);
        assertEquals(2, result.length);
        assertEquals(0.0, result[0], 0.001);
        assertEquals(0.0, result[1], 0.001);
    }

    @ParameterizedTest
    @CsvSource({
        "0.0, 0.0, 1.0",
        "1.0, 0.0, 1.0",
        "0.0, 1.0, 1.0",
        "-1.0, 0.0, 1.0",
        "0.5, 0.5, 1.0",
        "-0.5, -0.5, 1.0",
        "2.0, 3.0, 0.5"
    })
    void allVariations_shouldReturnValidCoordinates(double x, double y, double weight) {
        String[] variations = {"linear", "sinusoidal", "spherical", "swirl", "horseshoe", "handkerchief"};

        for (String name : variations) {
            Variation v = VariationFactory.get(name);
            double[] result = v.apply(x, y, weight);

            assertNotNull(result, "Variation " + name + " returned null");
            assertEquals(2, result.length, "Variation " + name + " should return array of length 2");

            assertFalse(Double.isNaN(result[0]), "Variation " + name + " x is NaN");
            assertFalse(Double.isNaN(result[1]), "Variation " + name + " y is NaN");

            assertFalse(Double.isInfinite(result[0]), "Variation " + name + " x is infinite");
            assertFalse(Double.isInfinite(result[1]), "Variation " + name + " y is infinite");
        }
    }
}
