package menu;

import snake2d.SPRITE_RENDERER;
import snake2d.util.gui.GuiSection;
import util.gui.misc.GButt;
import util.gui.panel.GPanel;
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
	private static final int TEXT_WIDTH = 704;
	private final Runnable onFrame;

	MpReportNotice(ReportNotice notice, Consumer<Boolean> answer, Runnable onFrame) {
		this.onFrame = onFrame;
		GuiSection content = new GuiSection();
		content.add(MpMenu.heading(TITLE));
		content.addDown(12, MpMenu.para(INTRO, TEXT_WIDTH));
		content.addDown(12, MpMenu.para(DETAILS, TEXT_WIDTH));
		content.addDown(12, MpMenu.para(STORAGE, TEXT_WIDTH));
		content.addDown(12, MpMenu.para(LOCAL, TEXT_WIDTH));
		content.addDown(16, MpMenu.rule(TEXT_WIDTH));
		content.addDown(12, new GButt.Checkbox("Don't show this again") {
			@Override
			protected void clickA() {
				notice.toggleDontAskAgain();
				selectedSet(notice.dontAskAgain());
			}
		});
		GuiSection buttons = new GuiSection();
		buttons.add(new GButt.ButtPanel("Share my logs", 216) {
			@Override
			protected void clickA() {
				answer.accept(true);
			}
		});
		buttons.addRightC(16, new GButt.ButtPanel("Don't share", 216) {
			@Override
			protected void clickA() {
				answer.accept(false);
			}
		});
		content.addC(buttons, content.body().cX(), content.body().y2() + 16 + buttons.body().height() / 2);
		content.body().centerIn(MenuScreen.inner);
		GPanel panel = new GPanel(content.body().width() + 32, content.body().height() + 32);
		panel.inner().centerIn(content);
		add(panel);
		add(content);
	}

	@Override
	public void render(SPRITE_RENDERER r, float ds) {
		GUI.Shadower.ren(r, ds);
		super.render(r, ds);
		onFrame.run();
	}

	@Override
	public boolean back(Menu menu) {
		return true;
	}
}
