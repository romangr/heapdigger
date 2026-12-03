package net.romangr.heapdigger.architecture;

import net.romangr.heapdigger.protocol.Product;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Names that modules cannot share through code (engine-mat must not depend on protocol) are kept in sync here. */
class NamingTest {

    @Test
    void indexMarkerMatchesProduct() throws Exception {
        Field f = Class.forName("net.romangr.heapdigger.engine.mat.IndexLayout").getDeclaredField("MARKER_SUFFIX");
        f.setAccessible(true);
        assertEquals(Product.INDEX_MARKER_SUFFIX, f.get(null));
    }
}
