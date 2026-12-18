package cuteness.game;

import game.GAME;
import init.constant.C;
import init.paths.PATHS;
import script.SCRIPT;
import settlement.main.SETT;
import settlement.room.infra.monument.ROOM_MONUMENT;
import snake2d.CORE;
import snake2d.SoundEffect;
import snake2d.util.file.FileGetter;
import snake2d.util.file.FilePutter;
import view.main.VIEW;

public final class RainChimesScript implements SCRIPT {
    private static final String ROOM_KEY = "MONUMENT_CUTENESS_RAIN_CHIMES";
    private static final String LANTERN_KEY = "MONUMENT_CUTENESS_ROOT_LANTERN";

    @Override
    public CharSequence name() {
        return "Cuteness Pack Rain Chimes";
    }

    @Override
    public CharSequence desc() {
        return "Plays nearby Rain Chimes during settlement rain and lights Root Lanterns.";
    }

    @Override
    public boolean isSelectable() {
        return false;
    }

    @Override
    public boolean forceInit() {
        return true;
    }

    @Override
    public SCRIPT_INSTANCE createInstance() {
        var sample = PATHS.AUDIO().mono.getFolder("cuteness").get("RainBell");
        new PetFollowers().add();
        return new RainAudio(monument(ROOM_KEY), CORE.getSoundCore().getEffect(sample),
                new RootLanternLights(monument(LANTERN_KEY)));
    }

    private static ROOM_MONUMENT monument(String key) {
        for (ROOM_MONUMENT room : SETT.ROOMS().MONUMENTS.all) {
            if (room.key.equals(key)) {
                return room;
            }
        }
        throw new IllegalStateException("[Cuteness Pack] Missing room " + key);
    }

    private static final class RainAudio implements SCRIPT_INSTANCE {
        private static final double INTERVAL_SECONDS = 3.0;
        private static final int HEARING_RADIUS = 12;

        private final ROOM_MONUMENT decoration;
        private final SoundEffect bell;
        private final RootLanternLights lanterns;
        private double untilChime;

        private RainAudio(ROOM_MONUMENT decoration, SoundEffect bell, RootLanternLights lanterns) {
            this.decoration = decoration;
            this.bell = bell;
            this.lanterns = lanterns;
        }

        @Override
        public void update(double ds) {
            if (SETT.exists()) {
                lanterns.update();
            }
            double rain = SETT.WEATHER().rain.getD();
            if (!SETT.exists() || rain <= 0 || SETT.WEATHER().snow.rainIsSnow()
                    || !VIEW.current().isSettlement()) {
                untilChime = 0;
                return;
            }
            if (ds <= 0) {
                return;
            }
            untilChime -= ds / Math.max(1.0, GAME.SPEED.speedTarget());
            if (untilChime > 0) {
                return;
            }
            untilChime = INTERVAL_SECONDS;

            // Positional effects only consult the game's RNG when this sample is already playing.
            if (bell.currentPlays() == 0) {
                ringNearest(rain);
            }
        }

        private void ringNearest(double rain) {
            var camera = VIEW.s().getWindow().pixels();
            int cameraX = camera.cX();
            int cameraY = camera.cY();
            int centerX = cameraX / C.TILE_SIZE;
            int centerY = cameraY / C.TILE_SIZE;
            int radiusPixels = HEARING_RADIUS * C.TILE_SIZE;
            int bestDistance = radiusPixels * radiusPixels;
            int ringingX = 0;
            int ringingY = 0;
            int bellCount = 0;
            int lastX = Math.min(SETT.TWIDTH - 1, centerX + HEARING_RADIUS);
            int lastY = Math.min(SETT.THEIGHT - 1, centerY + HEARING_RADIUS);
            for (int y = Math.max(0, centerY - HEARING_RADIUS); y <= lastY; y++) {
                for (int x = Math.max(0, centerX - HEARING_RADIUS); x <= lastX; x++) {
                    var room = decoration.get(x, y);
                    if (room == null || room.x1(x, y) != x || room.y1(x, y) != y) {
                        continue;
                    }
                    int width = room.width(x, y);
                    int px = x * C.TILE_SIZE + (width * C.TILE_SIZE) / 2;
                    int py = y * C.TILE_SIZE + (width * C.TILE_SIZE) / 2;
                    int dx = px - cameraX;
                    int dy = py - cameraY;
                    int distance = dx * dx + dy * dy;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        ringingX = px;
                        ringingY = py;
                        bellCount = width;
                    }
                }
            }
            if (bellCount > 0) {
                float pitch = 1.14f - 0.10f * (bellCount - 1);
                float gain = (float) (0.48 + 0.18 * rain);
                bell.play(ringingX, ringingY, pitch, gain, false);
            }
        }

        @Override
        public void save(FilePutter file) {
            // Audio playback is transient.
        }

        @Override
        public void load(FileGetter file) {
            untilChime = 0;
        }
    }
}
