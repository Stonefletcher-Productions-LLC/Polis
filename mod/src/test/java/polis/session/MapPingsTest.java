package polis.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import polis.lobby.LobbyPlayer;

class MapPingsTest {

    @Test
    void theHostChecksMapBoundsAndThrottlesRequestsForTheSamePlayer() {
        MapPings pings = new MapPings();
        pings.bounds(20, 10, 100, 90);
        assertFalse(pings.accept(4, true, 20, 9, "", 0));
        assertFalse(pings.accept(4, false, 1, 90, "", 0));
        assertTrue(pings.accept(4, true, 19, 9, " Observatory\n ", 0));
        assertFalse(pings.accept(4, false, 99, 89, "Too soon", 349_999_999L));
        assertEquals(new MapPings.Ping(4, true, 19, 9, "Observatory", 0), pings.latest());
        assertTrue(pings.accept(5, true, 1, 1, "", 349_999_999L));
        assertTrue(pings.accept(4, false, 99, 89, "Warehouse", 350_000_000L));
        assertEquals(2, pings.count());
        assertEquals(new MapPings.Ping(4, false, 99, 89, "Warehouse", 350_000_000L), pings.latest());
    }

    @Test
    void guestTakesEveryAcceptedPingAndExpiresItByReceiptTime() {
        MapPings pings = new MapPings();
        pings.bounds(20, 10, 100, 90);
        assertTrue(pings.set(1, true, 3, 5, "", 100));
        assertTrue(pings.set(1, false, 50, 45, "x".repeat(100), 101));
        assertTrue(pings.set(2, true, 5, 3, "", 102));
        assertEquals(2, pings.count());
        assertEquals(MapPings.MAX_LABEL, pings.get(0).label().length());
        pings.retain(List.of(new LobbyPlayer(1, "Ann", false)));
        assertEquals(1, pings.count());
        pings.expire(101 + MapPings.LIFETIME_NANOS - 1);
        assertEquals(1, pings.count());
        pings.expire(101 + MapPings.LIFETIME_NANOS);
        assertNull(pings.latest());
    }
}
