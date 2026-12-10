package polis.game;

import init.sprite.UI.UI;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.color.ColorImp;
import snake2d.util.gui.GuiSection;
import snake2d.util.gui.renderable.RENDEROBJ;
import snake2d.util.sprite.SPRITE;
import util.gui.panel.GPanel;

/** Shared Polis detailing on top of the game's own menu and panel widgets. */
public final class CoopChrome {

    public static final COLOR GOLD = new ColorImp(127, 107, 67);
    public static final COLOR PARCHMENT = new ColorImp(127, 119, 98);
    public static final COLOR RULE = new ColorImp(83, 68, 44);
    private static final COLOR WAX = new ColorImp(65, 32, 26);

    private CoopChrome() {
    }

    public static RENDEROBJ seal() {
        SPRITE letter = UI.FONT().H2.getText("P");
        int size = Math.max(letter.height(), letter.width()) + 8;
        return new RENDEROBJ.RenderImp(size, size) {
            @Override
            public void render(SPRITE_RENDERER r, float ds) {
                WAX.render(r, body);
                GOLD.renderFrame(r, body, 0, 1);
                RULE.renderFrame(r, body, -2, 1);
                PARCHMENT.bind();
                letter.renderC(r, body.cX(), body.cY());
                COLOR.unbind();
            }
        };
    }

    /** Native large panel for the co-op controls layered on the world generator. */
    public static void frame(GuiSection content, CharSequence title) {
        GPanel panel = panel(content.body().width(), content.body().height(), title).setBig();
        panel.inner().set(content);
        content.add(panel);
        content.moveLastToBack();
    }

    public static GPanel panel(int width, int height, CharSequence title) {
        GPanel panel = new GPanel(width, height) {
            private final RENDEROBJ seal = seal();

            @Override
            public void renderTitle(SPRITE_RENDERER renderer) {
                super.renderTitle(renderer);
                int sealX = inner().cX() - title().width() / 2 - seal.body().width() - 12;
                if (sealX < body().x1() + 8)
                    return;
                seal.body().moveX1(sealX).moveCY(body().y1());
                seal.render(renderer, 0);
            }
        };
        panel.setTitle(title);
        panel.title().color(PARCHMENT);
        return panel;
    }
}
