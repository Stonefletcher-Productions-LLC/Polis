package menu;

import init.constant.C;
import init.sprite.UI.UI;
import polis.game.CoopChrome;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.color.OPACITY;
import snake2d.util.datatypes.Rec;
import snake2d.util.gui.GuiSection;
import snake2d.util.gui.renderable.RENDEROBJ;
import snake2d.util.sprite.SPRITE;
import view.menu.MenuScreen;

/** Polis front end over the native frieze. Header and actions share the same inset rules. */
abstract class MpMenuScreen extends GuiSection {

    private final GuiSection actions = new GuiSection();
    private final Rec layout = new Rec(MenuScreen.bounds).centerIn(C.DIM());

    MpMenuScreen(CharSequence title) {
        body().set(layout);
        int band = UI.FONT().H1.height() + 16;
        add(new RENDEROBJ.RenderImp(layout.width() - 36, layout.height() + 2 * band) {
            @Override
            public void render(SPRITE_RENDERER r, float ds) {
                OPACITY.O75.bind();
                COLOR.BLACK.render(r, body.x1(), body.x2(), body.y1(), body.y1() + band);
                COLOR.BLACK.render(r, body.x1(), body.x2(), body.y2() - band, body.y2());
                OPACITY.unbind();
            }
        }, layout.x1() + 18, layout.y1() - band);
        RENDEROBJ seal = CoopChrome.seal();
        seal.body().moveX1Y1(layout.x1() + 26, layout.y1() - seal.body().height());
        add(seal);

        RENDEROBJ heading = new RENDEROBJ.Sprite(UI.FONT().H1.getText(title)).setColor(CoopChrome.PARCHMENT);
        heading.body().centerX(layout).moveY2(layout.y1() - 4);
        add(heading);

        MenuScreen.ScreenButton back = new MenuScreen.ScreenButton(GUI.getBigTexts(GUI.¤¤back)) {
            @Override
            protected void clickA() {
                back();
            }
        };
        back.body().moveX2(layout.x2() - 26).moveY2(layout.y1() - 4);
        add(back);

        add(new RENDEROBJ.RenderImp(layout.width() - 36, layout.height()) {
            @Override
            public void render(SPRITE_RENDERER r, float ds) {
                rule(r, body.x1(), body.x2(), body.y1());
                rule(r, body.x1(), body.x2(), body.y2() - 4);
            }
        }, layout.x1() + 18, layout.y1());
        add(actions, layout.cX(), layout.y2() + 8);
    }

    private static void rule(SPRITE_RENDERER r, int x1, int x2, int y) {
        CoopChrome.GOLD.render(r, x1, x2, y, y + 1);
        CoopChrome.RULE.render(r, x1, x2, y + 3, y + 4);
        CoopChrome.GOLD.render(r, x1, x1 + 4, y - 2, y + 6);
        CoopChrome.GOLD.render(r, x2 - 4, x2, y - 2, y + 6);
    }

    final void addButt(RENDEROBJ button) {
        actions.addRightC(24, button);
        actions.body().centerX(layout).moveY1(layout.y2() + 8);
    }

    protected abstract void back();

    static class Action extends MenuScreen.ScreenButton {
        private final SPRITE label;

        Action(CharSequence text) {
            this(UI.FONT().H1.getText(text));
        }

        private Action(SPRITE label) {
            super(label);
            this.label = label;
        }

        @Override
        protected void render(SPRITE_RENDERER r, float ds, boolean active, boolean selected, boolean hovered) {
            if (hovered || selected) {
                super.render(r, ds, active, selected, hovered);
                return;
            }
            (active ? CoopChrome.PARCHMENT : CoopChrome.RULE).bind();
            label.render(r, body);
            COLOR.unbind();
        }
    }
}
