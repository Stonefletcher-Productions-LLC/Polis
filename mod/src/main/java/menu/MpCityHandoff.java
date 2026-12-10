package menu;

import init.sprite.UI.UI;
import polis.campaign.HandoffNote;
import polis.session.SetupSession;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.gui.renderable.RENDEROBJ;
import snake2d.util.sprite.text.Font;
import util.gui.misc.GButt;

/** Polis: the campaign note that tells players what the city needs next. */
final class MpCityHandoff extends MpWindow {

	private static final int WIDTH = 520;

	private final SetupSession setup;
	private MpChatField edit;

	static GButt.ButtPanel button(SetupSession setup) {
		return new GButt.ButtPanel("City Handoff") {
			private MpCityHandoff window;

			@Override
			protected void renAction() {
				activeSet(setup.playing() && !setup.closed());
			}

			@Override
			protected void clickA() {
				if (!setup.playing() || setup.closed())
					return;
				if (window != null && window.isActivated()) {
					window.close();
					return;
				}
				window = new MpCityHandoff(setup);
				window.open();
			}
		};
	}

	private MpCityHandoff(SetupSession setup) {
		super("City Handoff");
		this.setup = setup;
		Font font = UI.FONT().M;
		inner.add(new RENDEROBJ.RenderImp(WIDTH, font.height() * 8) {
			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				String note = setup.handoff();
				(note.isEmpty() ? COLOR.WHITE65 : COLOR.WHITE100).bind();
				font.render(r, note.isEmpty() ? "The host hasn't left a note yet." : note,
						body.x1(), body.y1(), body.width(), 1.0);
				COLOR.unbind();
			}
		}, 0, 0);
		if (setup.isHost()) {
			edit = new MpChatField(WIDTH, HandoffNote.MAX_TEXT, "Write a handoff note", this::save);
			edit.set(setup.handoff());
			inner.addDown(6, edit);
			inner.addDown(8, new GButt.ButtPanel("Save note") {
				@Override
				protected void clickA() {
					save(edit.text());
				}
			});
			inner.addRightC(8, new GButt.ButtPanel("Clear draft") {
				@Override
				protected void clickA() {
					edit.set("");
				}
			});
		}
		GButt.ButtPanel close = new GButt.ButtPanel(setup.isHost() ? "Cancel" : "Close") {
			@Override
			protected void clickA() {
				close();
			}
		};
		if (setup.isHost())
			inner.addRightC(8, close);
		else
			inner.addDown(8, close);
	}

	private void save(String text) {
		if (setup.playing() && !setup.closed())
			setup.setHandoff(text);
		close();
	}

	@Override
	protected void deactivateAction() {
		if (edit != null)
			edit.unfocus();
	}

	@Override
	void frame() {
		if (setup.closed())
			close();
	}
}
