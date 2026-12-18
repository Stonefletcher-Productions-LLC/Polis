package cuteness.game;

import init.constant.C;
import settlement.main.SETT;
import settlement.room.infra.monument.ROOM_MONUMENT;

/**
 * Gives every built Root Lantern the game's own point light. The settlement saves the lights,
 * and removing the lantern room clears the lights on its tiles, so this only adds what is missing.
 * Lanterns in older saves light up on the first pass; a few map rows are checked per update.
 */
final class RootLanternLights {
    private static final int ROWS_PER_UPDATE = 8;

    private final ROOM_MONUMENT lantern;
    private int row;

    RootLanternLights(ROOM_MONUMENT lantern) {
        this.lantern = lantern;
    }

    void update() {
        int last = Math.min(SETT.THEIGHT, row + ROWS_PER_UPDATE);
        for (int y = row; y < last; y++) {
            for (int x = 0; x < SETT.TWIDTH; x++) {
                var room = lantern.get(x, y);
                if (room != null && room.x1(x, y) == x && room.y1(x, y) == y) {
                    light(x, y, room.width(x, y));
                }
            }
        }
        row = last == SETT.THEIGHT ? 0 : last;
    }

    /** A candle for the small lantern; torch light, centred on the lantern, for the larger ones. */
    private static void light(int x, int y, int size) {
        if (size == 3) {
            x++;
            y++;
        }
        if (SETT.LIGHTS().is(x, y)) {
            return;
        }
        if (size == 1) {
            SETT.LIGHTS().candle(x, y, 0);
        } else if (size == 2) {
            SETT.LIGHTS().torch(x, y, C.TILE_SIZEH);
        } else {
            SETT.LIGHTS().torchBig(x, y, 0);
        }
    }
}
