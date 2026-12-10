package menu;

import snake2d.util.gui.GuiSection;
import snake2d.util.gui.clickable.CLICKABLE;
import snake2d.util.gui.renderable.RENDEROBJ;
import view.menu.MenuScreen;

/** Polis: Multiplayer: create, load (a campaign save, SOS-64) or join a lobby (spec §5, lobby step 1). */
final class MpScreenMain extends GUI.Shadower implements SC {

	/** The width of the screen's explanation, so its lines wrap alike. */
	private static final int TEXT_WIDTH = 720;

	MpScreenMain(MpMenu mp) {
		MenuScreen screen = new MenuScreen("Polis", GUI.labelColor) {
			@Override
			protected void back() {
				mp.menu.switchScreen(mp.menu.main);
			}
		};
		add(screen);

		GuiSection col = new GuiSection();
		RENDEROBJ tagline = MpMenu.heading("One city, tick for tick.");
		RENDEROBJ blurb = MpMenu.para("Deterministic lockstep: every PC runs the whole city, and only your clicks travel, each"
				+ " one applied on every PC at the same tick.", TEXT_WIDTH);
		col.add(tagline);
		col.addDown(8, blurb);
		tagline.body().moveCX(blurb.body().cX()); // centred over the lines below it

		col.addDown(18, MpMenu.rule(TEXT_WIDTH));
		col.addDown(22, buttons(mp));
		col.addDown(28, MpMenu.note("Load Saved Lobby resumes a campaign the host saved from the multiplayer panel."));

		col.body().centerIn(MenuScreen.inner);
		add(col);
	}

	/** The screen's four ways in (spec §5, lobby step 1), in the order the lobby steps take them. */
	private static GuiSection buttons(MpMenu mp) {
		GuiSection col = new GuiSection();
		CLICKABLE b = GUI.getNavButt("create lobby");
		b.clickActionSet(() -> mp.menu.switchScreen(mp.create));
		col.addDown(0, b);

		b = GUI.getNavButt("load saved lobby");
		b.clickActionSet(mp::openResume);
		col.addDown(8, b);

		b = GUI.getNavButt("join by IP");
		b.clickActionSet(() -> mp.menu.switchScreen(mp.join));
		col.addDown(8, b);

		b = GUI.getNavButt("join through Steam");
		b.clickActionSet(mp::openSteamJoin);
		col.addDown(8, b);
		return col;
	}

	@Override
	public boolean back(Menu menu) {
		menu.switchScreen(menu.main);
		return true;
	}
}
