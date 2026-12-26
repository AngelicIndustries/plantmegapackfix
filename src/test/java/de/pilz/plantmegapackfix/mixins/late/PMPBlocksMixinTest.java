package de.pilz.plantmegapackfix.mixins.late;

import static org.junit.Assert.*;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.regex.PatternSyntaxException;

import org.junit.Test;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;

public class PMPBlocksMixinTest {

    private static final class Search implements LocalIntRef {

        private int kind;
        private int classifications;
        private int fallbacks;

        @Override
        public int get() {
            return kind;
        }

        @Override
        public void set(int value) {
            classifications++;
            kind = value;
        }

        boolean matches(String id, String query) throws Throwable {
            Operation<Boolean> original = args -> {
                fallbacks++;
                return ((String) args[0]).matches((String) args[1]);
            };
            Method handler = PMPBlocksMixin.class.getDeclaredMethod(
                "pmpfix$matchPlantId",
                String.class,
                String.class,
                Operation.class,
                LocalIntRef.class);
            handler.setAccessible(true);
            try {
                return (boolean) handler.invoke(new PMPBlocksMixin() {}, id, query, original, this);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }
    }

    @Test
    public void literalSearchOnlyClassifiesOnce() throws Throwable {
        Search search = new Search();
        assertFalse(search.matches("Plant_1", "plant_1"));
        assertFalse(search.matches("plant_10", "plant_1"));
        assertTrue(search.matches("plant_1", "plant_1"));
        assertEquals(1, search.classifications);
        assertEquals(0, search.fallbacks);
    }

    @Test
    public void patternsRetainOriginalMatching() throws Throwable {
        Search search = new Search();
        assertFalse(search.matches("leaf", "plant[0-9]+"));
        assertTrue(search.matches("plant12", "plant[0-9]+"));
        assertEquals(1, search.classifications);
        assertEquals(2, search.fallbacks);
        assertTrue(new Search().matches("abc", "a.c"));
        assertTrue(new Search().matches("leaf", "(?i)LEAF"));
    }

    @Test
    public void onlyShortAsciiIdentifiersBypassTheMatcher() throws Throwable {
        String limit = new String(new char[127]).replace('\0', 'x');
        for (String id : new String[] { "", "_", "AbC123", limit }) {
            Search search = new Search();
            assertTrue(search.matches(id, id));
            assertEquals(0, search.fallbacks);
        }
        for (String pattern : new String[] { "\u00e9", "leaf-1", limit + "x", "a.b" }) {
            Search search = new Search();
            assertTrue(search.matches(pattern, pattern));
            assertEquals(1, search.fallbacks);
        }
    }

    @Test
    public void fallbackPreservesErrors() {
        assertThrows(PatternSyntaxException.class, () -> new Search().matches("plant", "["));
        assertThrows(NullPointerException.class, () -> new Search().matches("plant", null));
        assertThrows(NullPointerException.class, () -> new Search().matches(null, "plant"));
    }
}
