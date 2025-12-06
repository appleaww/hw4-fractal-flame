package academy;

import academy.config.ArgsParser;
import academy.model.Affine;
import academy.model.Func;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ArgsParserTest {

    @Test
    void parseAffineParams_shouldParseSingleAffine() {
        String input = "0.1,0.2,0.3,0.4,0.5,0.6";
        List<Affine> result = ArgsParser.parseAffineParams(input);

        assertEquals(1, result.size());
        Affine affine = result.get(0);

        assertEquals(0.1, affine.a());
        assertEquals(0.2, affine.b());
        assertEquals(0.3, affine.c());
        assertEquals(0.4, affine.d());
        assertEquals(0.5, affine.e());
        assertEquals(0.6, affine.f());
    }

    @Test
    void parseAffineParams_shouldParseMultipleAffines() {
        String input = "0.1,0.2,0.3,0.4,0.5,0.6/0.7,0.8,0.9,1.0,1.1,1.2";
        List<Affine> result = ArgsParser.parseAffineParams(input);

        assertEquals(2, result.size());

        assertEquals(0.1, result.get(0).a());
        assertEquals(0.7, result.get(1).a());
        assertEquals(1.2, result.get(1).f());
    }

    @Test
    void parseAffineParams_shouldHandleEmptyString() {
        List<Affine> result = ArgsParser.parseAffineParams("");
        assertTrue(result.isEmpty());

        result = ArgsParser.parseAffineParams(null);
        assertTrue(result.isEmpty());

        result = ArgsParser.parseAffineParams("   ");
        assertTrue(result.isEmpty());
    }

    @Test
    void parseAffineParams_withInvalidFormat_shouldThrowException() {
        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseAffineParams("1,2,3,4,5"));

        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseAffineParams("0.5"));

        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseAffineParams("1,2,3,4,5,6,7"));

        assertThrows(NumberFormatException.class,
            () -> ArgsParser.parseAffineParams("a,b,c,d,e,f"));

        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseAffineParams("1,2,3,4,5,6//7,8,9,10,11,12"));
    }

    @Test
    void parseFunctions_shouldParseSingleFunction() {
        String input = "swirl:1.0";
        List<Func> result = ArgsParser.parseFunctions(input);

        assertEquals(1, result.size());
        assertEquals("swirl", result.get(0).name());
        assertEquals(1.0, result.get(0).weight());
    }

    @Test
    void parseFunctions_shouldParseMultipleFunctions() {
        String input = "swirl:1.0,horseshoe:0.8,spherical:0.5";
        List<Func> result = ArgsParser.parseFunctions(input);

        assertEquals(3, result.size());
        assertEquals("swirl", result.get(0).name());
        assertEquals("horseshoe", result.get(1).name());
        assertEquals("spherical", result.get(2).name());

        assertEquals(1.0, result.get(0).weight());
        assertEquals(0.8, result.get(1).weight());
        assertEquals(0.5, result.get(2).weight());
    }

    @Test
    void parseFunctions_shouldHandleSpaces() {
        String input = "swirl : 1.0 , horseshoe : 0.8 ";
        List<Func> result = ArgsParser.parseFunctions(input);

        assertEquals(2, result.size());
        assertEquals("swirl", result.get(0).name());
        assertEquals(1.0, result.get(0).weight());
        assertEquals("horseshoe", result.get(1).name());
        assertEquals(0.8, result.get(1).weight());
    }

    @Test
    void parseFunctions_shouldHandleEmptyString() {
        List<Func> result = ArgsParser.parseFunctions("");
        assertTrue(result.isEmpty());

        result = ArgsParser.parseFunctions(null);
        assertTrue(result.isEmpty());

        result = ArgsParser.parseFunctions("   ");
        assertTrue(result.isEmpty());
    }

    @Test
    void parseFunctions_withInvalidFormat_shouldThrowException() {
        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseFunctions("swirl"));

        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseFunctions("swirl-1.0"));

        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseFunctions("swirl:1.0:horseshoe:0.8"));

        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseFunctions(":1.0"));

        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseFunctions(":"));

        assertThrows(IllegalArgumentException.class,
            () -> ArgsParser.parseFunctions("swirl:"));

        assertThrows(NumberFormatException.class,
            () -> ArgsParser.parseFunctions("swirl:abc"));

        assertThrows(NumberFormatException.class,
            () -> ArgsParser.parseFunctions("swirl:1.2.3"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "swirl:1.0",
        "swirl:1.0,horseshoe:0.8",
        "swirl : 1.0 , horseshoe : 0.8 ",
        "linear:1.0,sinusoidal:0.5,spherical:0.3"
    })
    void parseFunctions_withValidInput_shouldNotThrowException(String input) {
        assertDoesNotThrow(() -> {
            List<Func> result = ArgsParser.parseFunctions(input);
            assertNotNull(result);
        });
    }

    @Test
    void parseCombinations_shouldWorkCorrectly() {

        {
            String affineStr = "0.5,0,0,0,0.5,0";
            String funcStr = "swirl:1.0";
            List<Affine> affines = ArgsParser.parseAffineParams(affineStr);
            List<Func> funcs = ArgsParser.parseFunctions(funcStr);

            assertEquals(1, affines.size());
            assertEquals(1, funcs.size());
        }

        {
            String affineStr = "0.1,0.2,0.3,0.4,0.5,0.6/0.7,0.8,0.9,1.0,1.1,1.2/0.1,0.1,0.1,0.1,0.1,0.1";
            String funcStr = "linear:1.0,sinusoidal:0.5";
            List<Affine> affines = ArgsParser.parseAffineParams(affineStr);
            List<Func> funcs = ArgsParser.parseFunctions(funcStr);

            assertEquals(3, affines.size());
            assertEquals(2, funcs.size());
        }

        {
            String affineStr = "";
            String funcStr = "swirl:1.0";
            List<Affine> affines = ArgsParser.parseAffineParams(affineStr);
            List<Func> funcs = ArgsParser.parseFunctions(funcStr);

            assertEquals(0, affines.size());
            assertEquals(1, funcs.size());
        }

        {
            String affineStr = "0.5,0.0,0.0,0.0,0.5,0.0/0.6,0.3,0.0,-0.3,0.6,0.4";
            String funcStr = "swirl : 1.0 , horseshoe : 0.8 , spherical : 0.5";
            List<Affine> affines = ArgsParser.parseAffineParams(affineStr);
            List<Func> funcs = ArgsParser.parseFunctions(funcStr);

            assertEquals(2, affines.size());
            assertEquals(3, funcs.size());
            assertEquals("swirl", funcs.get(0).name());
            assertEquals("horseshoe", funcs.get(1).name());
            assertEquals("spherical", funcs.get(2).name());
        }
    }

    @Test
    void parseAffineParams_withSpecialValues_shouldWork() {
        String input1 = "-0.5,-0.1,0.0,0.2,-0.3,0.4";
        List<Affine> result1 = ArgsParser.parseAffineParams(input1);
        assertEquals(1, result1.size());
        assertEquals(-0.5, result1.get(0).a());
        assertEquals(-0.1, result1.get(0).b());
        assertEquals(0.0, result1.get(0).c());
        assertEquals(0.2, result1.get(0).d());
        assertEquals(-0.3, result1.get(0).e());
        assertEquals(0.4, result1.get(0).f());

        String input2 = "10.5,20.0,30.0,40.0,50.0,60.0";
        List<Affine> result2 = ArgsParser.parseAffineParams(input2);
        assertEquals(1, result2.size());
        assertEquals(10.5, result2.get(0).a());
        assertEquals(60.0, result2.get(0).f());
    }

    @Test
    void parseFunctions_withSpecialValues_shouldWork() {
        String input1 = "linear:-1.0";
        List<Func> result1 = ArgsParser.parseFunctions(input1);
        assertEquals(1, result1.size());
        assertEquals("linear", result1.get(0).name());
        assertEquals(-1.0, result1.get(0).weight());

        String input2 = "swirl:0.0";
        List<Func> result2 = ArgsParser.parseFunctions(input2);
        assertEquals(1, result2.size());
        assertEquals("swirl", result2.get(0).name());
        assertEquals(0.0, result2.get(0).weight());

        String input3 = "horseshoe:1000.5";
        List<Func> result3 = ArgsParser.parseFunctions(input3);
        assertEquals(1, result3.size());
        assertEquals("horseshoe", result3.get(0).name());
        assertEquals(1000.5, result3.get(0).weight());

        String input4 = "linear:1.2e-3";
        List<Func> result4 = ArgsParser.parseFunctions(input4);
        assertEquals(1, result4.size());
        assertEquals("linear", result4.get(0).name());
        assertEquals(0.0012, result4.get(0).weight(), 0.0001);
    }
}
