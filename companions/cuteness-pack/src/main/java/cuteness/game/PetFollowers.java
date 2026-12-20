package cuteness.game;

import game.time.TIME;
import init.constant.C;
import settlement.entity.animal.AnimalSpecies;
import settlement.entity.humanoid.Humanoid;
import settlement.main.ON_TOP_RENDERABLE;
import settlement.main.SETT;
import settlement.stats.STATS;
import settlement.stats.equip.EquipCivic;
import snake2d.CORE;
import snake2d.Renderer;
import snake2d.util.color.RGB;
import snake2d.util.datatypes.DIR;
import util.rendering.RenderData;
import util.rendering.ShadowBatch;

/** Transient settlement decoration. Equipment remains the sole record of ownership. */
final class PetFollowers extends ON_TOP_RENDERABLE {
    private final EquipCivic pets;
    private final AnimalSpecies rabbit;
    private final AnimalSpecies calf;
    private final AnimalSpecies kakapo;

    // A missed frame or a colliding ID starts a fresh trail at the owner's feet.
    private static final int SLOTS = 8192;
    private final int[] ids = new int[SLOTS];
    private final int[] seen = new int[SLOTS];
    private final double[] x = new double[SLOTS];
    private final double[] y = new double[SLOTS];
    private final double[] stride = new double[SLOTS];
    private final int[] facing = new int[SLOTS];
    private int frame = 1;

    PetFollowers() {
        rabbit = species("CUTENESS_JACKRABBIT");
        calf = species("CUTENESS_HIGHLAND_CATTLE");
        kakapo = species("CUTENESS_KAKAPO");
        for (var item : STATS.EQUIP().civics()) {
            if (item.resource.key.equals("CUTENESS_PET")) {
                pets = item;
                return;
            }
        }
        throw new IllegalStateException("[Cuteness Pack] Missing equipment CUTENESS_PET");
    }

    private static AnimalSpecies species(String key) {
        for (var animal : SETT.ANIMALS().species) {
            if (animal.key().equals(key)) {
                return animal;
            }
        }
        throw new IllegalStateException("[Cuteness Pack] Missing animal " + key);
    }

    @Override
    public void render(ShadowBatch shadows, RenderData data, int zoomout, double ds) {
        frame++;
        if (zoomout > 2 || SETT.WORLD_AREA().isBattle) {
            return;
        }
        var renderer = CORE.renderer();
        renderer.newLayer(false, zoomout);
        TIME.light().apply(data.absBounds(), RGB.WHITE);
        render(renderer, shadows, data, ds);
    }

    @Override
    protected void render(Renderer renderer, ShadowBatch shadows, RenderData data, double ds) {
        var visible = SETT.ENTITIES().fill(data.gBounds());
        for (int i = 0; i < visible.size(); i++) {
            if (visible.get(i) instanceof Humanoid owner && pets.get(owner.indu()) > 0
                    && !SETT.TERRAIN().get(owner.tc().x(), owner.tc().y()).roofIs()) {
                drawPet(renderer, data, owner);
            }
        }
    }

    private void drawPet(Renderer renderer, RenderData data, Humanoid owner) {
        int id = owner.id();
        int slot = id & (SLOTS - 1);
        int cx = owner.body().cX();
        int cy = owner.body().cY();
        double dx = cx - x[slot];
        double dy = cy - y[slot];
        double distance = Math.hypot(dx, dy);
        double lead = C.TILE_SIZE * 0.90;
        boolean walking = false;
        if (seen[slot] != frame - 1 || ids[slot] != id || distance > 2 * C.TILE_SIZE) {
            DIR dir = owner.speed.dir();
            x[slot] = cx - lead * dir.xN();
            y[slot] = cy - lead * dir.yN();
            facing[slot] = dir.id() & 7;
            stride[slot] = 0;
        } else if (distance > lead + 0.01) {
            double step = distance - lead;
            x[slot] += dx * step / distance;
            y[slot] += dy * step / distance;
            facing[slot] = DIR.get(dx, dy).id();
            stride[slot] += step;
            walking = true;
        }
        ids[slot] = id;
        seen[slot] = frame;
        int px = (int) Math.round(x[slot]);
        int py = (int) Math.round(y[slot]);
        int tx = px >> C.T_SCROLL;
        int ty = py >> C.T_SCROLL;
        if (!SETT.IN_BOUNDS(tx, ty) || SETT.TERRAIN().get(tx, ty).roofIs() || SETT.PATH().solidity.is(tx, ty)) {
            return;
        }
        // Bit 0 keeps each owner's rabbit or calf from before the kakapo; bits 1 and 2 give one owner
        // in four a kakapo, taken evenly from both.
        int ran = STATS.RAN().get(owner.indu(), 0);
        var animal = ((ran >> 1) & 3) == 0 ? kakapo : (ran & 1) == 0 ? rabbit : calf;
        int row = walking ? 1 + ((int) (stride[slot] / (C.TILE_SIZE * 0.16)) & 1) : 0;
        animal.sheet.renderC(renderer, row * 8 + facing[slot], data.transformGX(px), data.transformGY(py));
    }
}
