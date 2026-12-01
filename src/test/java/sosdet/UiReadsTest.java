package sosdet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.lang.reflect.Constructor;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;

import org.junit.jupiter.api.Test;

/**
 * The patched game classes that the UI reads between steps (session 2's desyncs): a rectangle's shared iterator saves
 * no cursor (69-list-cursors), and every crate search a move order's warning runs keeps the step's state when it runs
 * outside the step (67-read-only-ui, 96-cmd-rooms). The classes load from the build's patched classes, then the game
 * jar, in a loader of their own.
 */
class UiReadsTest {

    private static final Path PATCHED = Paths.get(property("sosdet.gamePatchClasses"));
    private static final Path GAME_JAR = Paths.get(property("sosdet.gameJar"));

    private static String property(String key) {
        String value = System.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("SOSDET: system property " + key + " not set; run the tests through Gradle");
        }
        return value;
    }

    @Test
    void aRectanglesIteratorSavesNoCursor() throws Exception {
        try (URLClassLoader game = new URLClassLoader(new URL[] {PATCHED.toUri().toURL(), GAME_JAR.toUri().toURL()}, null)) {
            Class<?> rec = game.loadClass("snake2d.util.datatypes.Rec");
            Object r = rec.getConstructor(double.class, double.class, double.class, double.class).newInstance(0, 8, 0, 8);
            Constructor<?> iter = game.loadClass("snake2d.util.iterators.RECIter")
                    .getConstructor(game.loadClass("snake2d.util.datatypes.RECTANGLE"));
            Object fresh = iter.newInstance(r);
            Object used = iter.newInstance(r);
            Iterator<?> it = ((Iterable<?>) used).iterator();
            for (int i = 0; i < 11; i++) {
                it.next(); // a tooltip's loop that stopped at the 11th tile
            }
            assertArrayEquals(saved(fresh), saved(used), "a moved cursor changed the saved bytes");
        }
    }

    @Test
    void theCrateSearchesAWarningRunsAskWhetherTheyRunOutsideTheStep() throws IOException {
        String[] classes = {
            "settlement/room/infra/logistics/MoveOrderPull", // lsx, lsy: where job() starts
            "settlement/room/infra/logistics/MoveOrderPush", // ox, oy
            "settlement/room/infra/stockpile/StockpileInstance", // the crates' cursor, source and destination
            "settlement/room/infra/station/StationInstance", // the crates' cursor
            "settlement/room/infra/export/ExportInstance", // lastCX, lastCY
            "settlement/room/military/supply/SupplyInstance", // a new crate's resource, reset()
        };
        for (String c : classes) {
            Path file = PATCHED.resolve(c + ".class");
            assertTrue(Files.isRegularFile(file), c + " is not patched");
            String pool = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
            assertTrue(pool.contains("sosdet/Hooks") && pool.contains("outsideStep"), c + " never asks Hooks.outsideStep");
        }
    }

    private static byte[] saved(Object o) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(b)) {
            out.writeObject(o);
        }
        return b.toByteArray();
    }
}
