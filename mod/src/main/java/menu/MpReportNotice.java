package menu;

import init.constant.C;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.color.OPACITY;
import snake2d.util.gui.GuiSection;
import util.gui.misc.GButt;
import view.menu.MenuScreen;
import polis.lobby.ReportNotice;

import java.util.function.Consumer;

/** Main-menu modal, before opening a lobby or accepting an invite. */
final class MpReportNotice extends GuiSection implements SC {

	private static final String TITLE = "Help fix Polis";
	private static final String INTRO = "Share your game logs with the host when you play co-op?";
	private static final String DETAILS = "If you share, Polis copies your session and connection logs, recent crash reports,"
			+ " sync and gameplay recordings, and campaign saves and records to the host's computer to help fix sync problems."
			+ " Logs and recordings can include player names, system and connection details, and game events.";
	private static final String STORAGE = "Polis sends these reports only to the host. On the host's computer, look in"
			+ " the Songs of Syx data folder under polis/logs and polis/reports, by campaign and player.";
	private static final String LOCAL = "Polis keeps local logs on your computer either way. When you host, you receive"
			+ " reports from players who choose to share.";
	private static final int TEXT_WIDTH = 640;
	private final Runnable onFrame;

	MpReportNotice(ReportNotice notice, Consumer<Boolean> answer, Runnable onFrame) {
		this.onFrame = onFrame;
		add(MpMenu.heading(TITLE));
		addDown(12, MpMenu.para(INTRO, TEXT_WIDTH));
		addDown(12, MpMenu.para(DETAILS, TEXT_WIDTH));
		addDown(12, MpMenu.para(STORAGE, TEXT_WIDTH));
		addDown(12, MpMenu.para(LOCAL, TEXT_WIDTH));
		addDown(16, MpMenu.rule(TEXT_WIDTH));
		addDown(12, new GButt.Checkbox("Don't show this again") {
			@Override
			protected void clickA() {
				notice.toggleDontAskAgain();
				selectedSet(notice.dontAskAgain());
			}
		});
		GuiSection buttons = new GuiSection();
		buttons.add(new GButt.ButtPanel("Share my logs", 180) {
			@Override
			protected void clickA() {
				answer.accept(true);
			}
		});
		buttons.addRightC(16, new GButt.ButtPanel("Don't share", 180) {
			@Override
			protected void clickA() {
				answer.accept(false);
			}
		});
		addC(buttons, body().cX(), body().y2() + 16 + buttons.body().height() / 2);
		body().centerIn(MenuScreen.inner);
	}

	@Override
	public void render(SPRITE_RENDERER r, float ds) {
		OPACITY.O75.bind();
		COLOR.BLACK.render(r, 0, C.WIDTH(), 0, C.HEIGHT());
		OPACITY.unbind();
		super.render(r, ds);
		onFrame.run();
	}

	@Override
	public boolean back(Menu menu) {
		return true;
	}
}
