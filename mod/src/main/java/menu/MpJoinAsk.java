package menu;

import init.sprite.UI.UI;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.gui.renderable.RENDEROBJ;
import util.gui.misc.GButt;

/**
 * Polis: the host's popup when a PC asks to join the running game (spec §5 Co-op): Accept or Refuse. It never pauses
 * the game; the PC waits for the answer.
 */
final class MpJoinAsk extends MpWindow {

	private static final int WIDTH = 380;

	/** Who takes the host's answer. */
	interface Answer {
		void answer(boolean accept);
	}

	/** {@code coop}: the asking PC joins the shared city (spec §5 Co-op). */
	MpJoinAsk(Answer hotJoin, String name, boolean coop) {
		super("Join request");
		String text = coop ? name + " asks to join the game and play the city with you. Every game reloads the city for a"
				+ " moment as they come in."
				: name + " asks to join the game.";
		inner.add(new RENDEROBJ.RenderImp(WIDTH, UI.FONT().M.getHeight(text, WIDTH)) {
			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				COLOR.WHITE100.bind();
				UI.FONT().M.render(r, text, body.x1(), body.y1(), body.width(), 1.0);
				COLOR.unbind();
			}
		}, 0, 0);
		inner.addDown(8, new GButt.ButtPanel("Accept") {
			@Override
			protected void clickA() {
				hotJoin.answer(true);
			}
		});
		inner.addRightC(8, new GButt.ButtPanel("Refuse") {
			@Override
			protected void clickA() {
				hotJoin.answer(false);
			}
		});
	}

	@Override
	void frame() {
	}
}
