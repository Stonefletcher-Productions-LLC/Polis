package polis.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import polis.session.CameraViews.Place;
import polis.session.CameraViews.View;

class CameraViewsTest {

    @Test
    void movementIsThrottledWhileMapChangesAndStoppingAreImmediate() {
        CameraViews cameras = new CameraViews();
        assertNull(cameras.outgoing(Place.OFF, 0, 0, 0, 0));
        assertEquals(new View(Place.CITY, 100, 200, 3), cameras.outgoing(Place.CITY, 100, 200, 3, 0));
        assertNull(cameras.outgoing(Place.CITY, 101, 200, 3, 99_999_999));
        assertEquals(new View(Place.CITY, 101, 200, 3), cameras.outgoing(Place.CITY, 101, 200, 3, 100_000_000));
        assertEquals(new View(Place.WORLD, 2, 3, 2), cameras.outgoing(Place.WORLD, 2, 3, 2, 100_000_001));
        assertEquals(View.OFF, cameras.outgoing(Place.OFF, 0, 0, 0, 100_000_002));
        assertNull(cameras.outgoing(Place.OFF, 0, 0, 0, 2_000_000_000));
    }

    @Test
    void stillCamerasRefreshForLateJoinersAndOldSamplesExpire() {
        CameraViews cameras = new CameraViews();
        View view = new View(Place.CITY, 120, 30, 1);
        assertEquals(view, cameras.outgoing(Place.CITY, 120, 30, 1, 10));
        assertNull(cameras.outgoing(Place.CITY, 120, 30, 1, 1_000_000_009));
        assertEquals(view, cameras.outgoing(Place.CITY, 120, 30, 1, 1_000_000_010));
        cameras.received(1000, view, 20);
        assertEquals(view, cameras.of(1000, 3_000_000_019L));
        assertEquals(View.OFF, cameras.of(1000, 3_000_000_020L));
        cameras.received(1000, View.OFF, 21);
        assertEquals(View.OFF, cameras.of(1000, 21));
    }
}
