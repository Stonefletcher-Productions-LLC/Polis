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
		MpMenuScreen screen = new MpMenuScreen("Multiplayer") {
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
		col.addDown(22, choices(mp));
		col.addDown(28, MpMenu.note("Load Saved Lobby resumes a campaign the host saved from the multiplayer panel."));

		col.body().centerIn(MenuScreen.inner);
		add(col);
	}

	private static GuiSection choices(MpMenu mp) {
		GuiSection host = new GuiSection();
		host.add(MpMenu.heading("host a city"));
		host.addDown(12, choice("create lobby", () -> mp.menu.switchScreen(mp.create)));
		host.addDown(8, choice("load saved lobby", mp::openResume));

		GuiSection join = new GuiSection();
		join.add(MpMenu.heading("join a city"));
		join.addDown(12, choice("join through Steam", mp::openSteamJoin));
		join.addDown(8, choice("join by IP", () -> mp.menu.switchScreen(mp.join)));

		GuiSection choices = new GuiSection(host);
		choices.add(join, host.body().x1() + TEXT_WIDTH / 2, host.body().y1());
		return choices;
	}

	private static CLICKABLE choice(String label, Runnable choose) {
		CLICKABLE button = new MpMenuScreen.Action(label);
		button.clickActionSet(choose::run);
		return button;
	}

	@Override
	public boolean back(Menu menu) {
		menu.switchScreen(menu.main);
		return true;
	}
}
