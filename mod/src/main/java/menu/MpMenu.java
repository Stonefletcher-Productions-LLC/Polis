package menu;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import init.paths.PATHS;
import init.paths.PATHS.ResFolder;
import init.sprite.UI.UI;
import menu.GUI.COLORS;
import snake2d.LOG;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.file.Json;
import snake2d.util.gui.GuiSection;
import snake2d.util.gui.clickable.CLICKABLE;
import snake2d.util.gui.renderable.RENDEROBJ;
import snake2d.util.misc.ACTION;
import snake2d.util.sprite.SPRITE;
import polis.campaign.DataLayout;
import polis.game.CoopChrome;
import polis.game.DataFolders;
import polis.game.LauncherSettings;
import polis.lobby.Builds;
import polis.lobby.LobbyPrefs;
import polis.lobby.ReportNotice;
import polis.net.SteamNode;
import polis.session.LobbySession;
import util.info.INFO;

/**
 * Polis: the multiplayer screens of the main menu (SOS-49). Hook M1 in ScMain adds the button
 * {@link #button(Menu)} returns; everything else lives here, in the game's package because the menu's screen
 * interface SC is package-private. One instance per Menu, made on the first click (or a Steam invite, SOS-103), so no state outlives the menu.
 */
final class MpMenu {

	final Menu menu;
	final LobbyPrefs prefs;
	final Builds builds = MpBuilds.local();
	final Modes modes;
	final MpScreenMain main;
	final MpScreenCreate create;
	final MpScreenJoin join;
	final MpScreenSteamJoin steamJoin;
	final MpScreenResume resume;
	/** Create Lobby's co-op from a save: the game's saves (spec §5 Co-op). */
	final MpScreenCoopSave coopSave;
	final MpScreenLobby lobby;
	/** The main menu's watch for a friend's accepted Steam invite (SOS-103). */
	final MpInviteWatch invites;
	/** Test tooling: the autopilot, or null in play. */
	final MpAutopilot autopilot = MpAutopilot.fromEnv();
	private final Path prefsFile;
	private final ReportNotice reportNotice;

	/**
	 * The Multiplayer button of the main menu (hook M1). It is rendered every frame the main menu shows, so it also
	 * keeps the Steam invite watch going there (SOS-103); the test autopilot drives the menu from it instead.
	 */
	static CLICKABLE button(Menu menu) {
		moveOldData();
		LauncherSettings.restore(); // back from a multiplayer game, or never in one: single player keeps the launcher's settings
		CLICKABLE b = GUI.getNavButt("multiplayer");
		MpInviteWatch invites = new MpInviteWatch();
		DataLayout layout = DataFolders.layout();
		LobbyPrefs prefs = loadPrefs(layout.lobbyPrefsToRead());
		Path prefsFile = layout.lobbyPrefs();
		ReportNotice notice = new ReportNotice(prefs);
		MpMenu[] mp = new MpMenu[1];
		b.clickActionSet(new ACTION() {

			@Override
			public void exe() {
				if (notice.pending())
					return; // the render below opens the startup modal
				if (mp[0] == null)
					mp[0] = new MpMenu(menu, invites, prefs, prefsFile, notice);
				menu.switchScreen(mp[0].main);
			}
		});
		MpAutopilot autopilot = MpAutopilot.fromEnv();
		return new GuiSection(b) {

			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				super.render(r, ds);
				if (notice.pending()) {
					if (autopilot != null && !autopilot.previewsReports()) {
						notice.answer(prefs.reports); // automation uses its isolated profile's setting
					} else {
						Consumer<Boolean> answer = share -> {
							notice.answer(share);
							savePrefs(prefs, prefsFile);
							menu.switchScreen(menu.main);
						};
						// Steam can receive an invite while the modal is open. The main menu joins it only after the answer.
						Runnable onFrame = autopilot == null ? invites::frame : () -> autopilot.reportNotice(() -> answer.accept(prefs.reports));
						menu.switchScreen(new MpReportNotice(notice, answer, onFrame));
						return;
					}
				}
				if (mp[0] == null && autopilot != null)
					mp[0] = new MpMenu(menu, invites, prefs, prefsFile, notice);
				if (autopilot != null) {
					// Test tooling (MpAutopilot): the button opens the lobby by itself, and the autopilot runs its own Steam
					mp[0].autopilot.menu(mp[0]); // the menu's own autopilot, which the lobby screen also drives
					return;
				}
				long lobby = invites.frame();
				if (lobby == 0)
					return;
				if (mp[0] == null)
					mp[0] = new MpMenu(menu, invites, prefs, prefsFile, notice);
				mp[0].joinInvite(lobby);
			}
		};
	}

	/**
	 * Moves an older version's files into {@code songsofsyx\polis}, once (SOS-155); a later start retries what
	 * couldn't move, which every lookup still finds where it was.
	 */
	private static void moveOldData() {
		DataLayout.Migration m;
		try {
			m = DataFolders.layout().migrate();
		} catch (UncheckedIOException e) {
			// a folder that can't be listed: the main menu still opens, and the lookups read both places
			LOG.err("Polis: moving an older version's files stopped: " + e.getMessage() + ": " + e.getCause());
			return;
		}
		if (m.moved() > 0 || m.done())
			LOG.ln("Polis: moved " + m.moved() + " of an older version's files and folders into polis" + (m.done() ? ", all done" : ""));
		for (String left : m.left())
			LOG.err("Polis: stays in the old place for now: " + left);
		for (String note : m.notes())
			LOG.ln("Polis: " + note);
	}

	private MpMenu(Menu menu, MpInviteWatch invites, LobbyPrefs prefs, Path prefsFile, ReportNotice reportNotice) {
		this.menu = menu;
		this.invites = invites;
		this.prefs = prefs;
		this.prefsFile = prefsFile;
		this.reportNotice = reportNotice;
		LauncherSettings.multiplayer(); // every multiplayer game is built after this, a restart's too
		if (prefs.keyIsNew)
			savePrefs(); // a joining PC may never press a button that saves: its key must outlive this game (SOS-64)
		modes = new Modes(menu);
		main = new MpScreenMain(this);
		create = new MpScreenCreate(this);
		join = new MpScreenJoin(this);
		steamJoin = new MpScreenSteamJoin(this);
		resume = new MpScreenResume(this);
		coopSave = new MpScreenCoopSave(this);
		lobby = new MpScreenLobby(this);
		// SOS-238: these screens hear invites too; Join through Steam hears them itself, and a lobby has its own Steam
		for (GuiSection screen : new GuiSection[] { main, create, join, resume, coopSave })
			screen.add(inviteEar(), screen.body().x1(), screen.body().y1());
	}

	/**
	 * Draws nothing: while its screen draws, the main menu's Steam invite watch goes on (SOS-238), and an invite or Join
	 * Game accepted in Steam joins that lobby, as on the main menu (SOS-103).
	 */
	private RENDEROBJ inviteEar() {
		return new RENDEROBJ.RenderImp(0, 0) {
			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				long lobby = invites.frame();
				if (lobby != 0)
					joinInvite(lobby);
			}
		};
	}

	/** An invite accepted in Steam: Join through Steam joins its lobby with the watch's node and opens the lobby screen. */
	private void joinInvite(long lobby) {
		steamJoin.joinInvite(invites.take(), lobby);
	}

	private static LobbyPrefs loadPrefs(Path file) {
		try {
			return LobbyPrefs.load(file);
		} catch (IOException e) {
			LOG.err("Polis: can't read " + file + ", using defaults: " + e.getMessage());
			return LobbyPrefs.defaults();
		}
	}

	void savePrefs() {
		savePrefs(prefs, prefsFile);
	}

	/** Remembers the host's map size. Holds only the prefs and their file, not the menu, so it can outlive the menu. */
	IntConsumer mapSizeMemory() {
		LobbyPrefs p = prefs;
		Path file = prefsFile;
		return size -> {
			p.mapSize = size;
			savePrefs(p, file);
		};
	}

	private static void savePrefs(LobbyPrefs prefs, Path file) {
		try {
			prefs.save(file);
			prefs.keyIsNew = false;
		} catch (IOException e) {
			LOG.err("Polis: can't save " + file + ": " + e.getMessage());
		}
	}

	/** Opens the lobby screen; {@code steam} is the host's Steam lobby (for invites), or null. */
	void openLobby(LobbySession session, SteamNode steam) {
		lobby.open(session, steam, MpLobbyLog.open(session, prefs.name, builds, reportNotice.sharing()));
		menu.switchScreen(lobby);
	}

	/** Load Saved Lobby: this PC's campaign saves, listed afresh (SOS-64). */
	void openResume() {
		resume.open();
		menu.switchScreen(resume);
	}

	/** Create Lobby's co-op from a save: the game's saves, listed afresh (spec §5 Co-op). */
	void openCoopSave() {
		coopSave.open();
		menu.switchScreen(coopSave);
	}

	void openSteamJoin() {
		steamJoin.open(invites.take());
		menu.switchScreen(steamJoin);
	}

	/** A label of fixed width followed by a field, for the forms. */
	static GuiSection row(CharSequence label, RENDEROBJ field) {
		GuiSection row = new GuiSection();
		SPRITE text = UI.FONT().H2.getText(label);
		row.add(new RENDEROBJ.RenderImp(220, field.body().height()) {
			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				CoopChrome.PARCHMENT.bind();
				text.renderCY(r, body.x1(), body.cY());
				COLOR.unbind();
			}
		});
		row.addRightC(8, field);
		return row;
	}

	/** A line of small label-coloured text. */
	static RENDEROBJ note(CharSequence text) {
		RENDEROBJ.Sprite n = new RENDEROBJ.Sprite(GUI.getSmallText(text));
		n.setColor(CoopChrome.PARCHMENT);
		return n;
	}

	/** A heading over a group of rows, in the menu's gold. */
	static RENDEROBJ heading(CharSequence text) {
		RENDEROBJ.Sprite h = new RENDEROBJ.Sprite(UI.FONT().H2.getText(text));
		h.setColor(CoopChrome.PARCHMENT);
		return h;
	}

	/** A short explanation in the menu's gold, wrapped at {@code width}. */
	static RENDEROBJ para(CharSequence text, int width) {
		return new RENDEROBJ.RenderImp(width, UI.FONT().M.getHeight(text, width)) {

			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				CoopChrome.PARCHMENT.bind();
				UI.FONT().M.render(r, text, body.x1(), body.y1(), body.width(), 1.0);
				COLOR.unbind();
			}
		};
	}

	/** A one-pixel rule in the menu's gold, dividing a screen's groups as the game's own screens do. */
	static RENDEROBJ rule(int width) {
		return new RENDEROBJ.RenderImp(width, 1) {

			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				CoopChrome.RULE.render(r, body.x1(), body.x2(), body.y1(), body.y2());
			}
		};
	}

	/** The game's difficulty modes (the player/mode folder), as the random game screen lists them. */
	static final class Modes {

		final String[] keys;
		final CharSequence[] names;
		/** Each mode's description, as the random game screen shows it on hover. */
		final CharSequence[] descs;
		final SPRITE[] icons;

		private Modes(Menu menu) {
			ResFolder path = PATHS.PLAYER().folder("mode");
			keys = path.init.getFiles();
			names = new CharSequence[keys.length];
			descs = new CharSequence[keys.length];
			icons = new SPRITE[keys.length];
			for (int i = 0; i < keys.length; i++) {
				INFO info = new INFO(new Json(path.text.gets(keys[i])));
				names[i] = info.name;
				descs[i] = info.desc;
				icons[i] = menu.res.s().modeIcons[new Json(path.init.gets(keys[i])).i("ICON_I")];
			}
		}

		/** Index of a mode key, or 0 (the first mode) if this game has no such mode. */
		int index(String key) {
			for (int i = 0; i < keys.length; i++)
				if (keys[i].equals(key))
					return i;
			return 0;
		}

		/** A mode's name, or its key if this game has no such mode (a host with other mods). */
		CharSequence name(String key) {
			for (int i = 0; i < keys.length; i++)
				if (keys[i].equals(key))
					return names[i];
			return key;
		}
	}
}
