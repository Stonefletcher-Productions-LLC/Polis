package menu;

import java.io.IOException;

import init.sprite.UI.UI;
import menu.GUI.COLORS;
import snake2d.SPRITE_RENDERER;
import snake2d.util.gui.GuiSection;
import snake2d.util.gui.renderable.RENDEROBJ;
import polis.lobby.Lobby;
import polis.lobby.LobbyPrefs;
import polis.session.JoinedLobby;
import util.gui.misc.GText;
import util.gui.panel.GPanel;
import view.menu.MenuScreen;

/** Polis: Join by IP: the player's name and the host's address and port (spec §5, lobby step 3). */
final class MpScreenJoin extends GUI.Shadower implements SC {

	/** The width of the screen's help text, so its lines wrap alike. */
	private static final int TEXT_WIDTH = 860;

	private final MpMenu mp;
	private final MpInput name;
	private final MpInput address;
	private final MpInput port;
	private final GText error = new GText(UI.FONT().M, 160);

	MpScreenJoin(MpMenu mp) {
		this.mp = mp;
		MenuScreen screen = new MenuScreen("join by IP", GUI.labelColor) {
			@Override
			protected void back() {
				mp.menu.switchScreen(mp.main);
			}
		};
		screen.addButt(new MenuScreen.ScreenButton("join") {
			@Override
			protected void clickA() {
				join();
			}
		});
		add(screen);

		GuiSection form = new GuiSection();
		name = new MpInput(Lobby.MAX_NAME, false, mp.prefs.name);
		form.addDown(0, MpMenu.row("your name", name));
		address = new MpInput(40, false, mp.prefs.address);
		form.addDown(8, MpMenu.row("host address", address));
		port = new MpInput(5, true, Integer.toString(mp.prefs.port));
		form.addDown(8, MpMenu.row("port", port));
		form.addDown(24, MpMenu.note("If the host can't take a direct IP connection, use a virtual LAN"));
		form.addDown(4, MpMenu.note("such as Radmin VPN, Tailscale or ZeroTier, with the host's IP there."));

		/*
		 * Co-op only, because a classic lobby still has a city each and lets the others visit it (spec §5 Co-op 4), so the
		 * three lines must not be read as the whole mod's design.
		 */
		form.addDown(22, MpMenu.rule(TEXT_WIDTH));
		form.addDown(14, MpMenu.heading("Co-op: how this differs from other multiplayer mods"));
		form.addDown(6, MpMenu.para("One shared city: nobody streams their screen, and there are no separate cities to visit.",
				TEXT_WIDTH));
		form.addDown(2, MpMenu.para("Your own view never waits on the host: the city is simulated on your PC.", TEXT_WIDTH));
		form.addDown(2, MpMenu.para("Every PC checks the same state; a PC that drifts reloads the host's city instead of"
				+ " quietly diverging.", TEXT_WIDTH));

		error.color(COLORS.error);
		form.addDown(16, new RENDEROBJ.RenderImp(600, UI.FONT().M.height() * 2) {
			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				error.render(r, body.x1(), body.y1());
			}
		});

		form.body().centerIn(MenuScreen.inner);
		GPanel panel = new GPanel(form.body().width() + 16, form.body().height() + 16);
		panel.inner().centerIn(form);
		add(panel);
		add(form);
	}

	@Override
	public void render(SPRITE_RENDERER r, float ds) {
		super.render(r, ds);
		if (mp.autopilot != null)
			mp.autopilot.previewIpJoin(mp.menu);
	}

	private void join() {
		String host = address.text();
		int p = LobbyPrefs.parsePort(port.text());
		if (host.isEmpty()) {
			error.clear().add("Type the host's address.");
			return;
		}
		if (p < 0) {
			error.clear().add("The port must be a number from 1 to 65535.");
			return;
		}
		String n = Lobby.cleanName(name.text());
		mp.prefs.name = n;
		mp.prefs.address = host;
		mp.prefs.port = p;
		mp.savePrefs();
		try {
			JoinedLobby lobby = new JoinedLobby(host, p, n, mp.prefs.playerKey, mp.builds);
			error.clear();
			mp.openLobby(lobby, null);
		} catch (IOException e) {
			error.clear().add("Can't connect: ").add(String.valueOf(e.getMessage()));
		}
	}

	@Override
	public boolean back(Menu menu) {
		menu.switchScreen(mp.main);
		return true;
	}
}
