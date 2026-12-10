package menu;

import java.util.ArrayList;
import java.util.List;

import init.constant.C;
import init.sprite.UI.UI;
import polis.game.CoopChrome;
import snake2d.util.datatypes.DIR;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.color.OPACITY;
import snake2d.util.datatypes.COORDINATE;
import snake2d.util.gui.GuiSection;
import snake2d.util.gui.clickable.CLICKABLE;
import snake2d.util.gui.clickable.Scrollable;
import snake2d.util.gui.renderable.RENDEROBJ;
import polis.lobby.LobbyPlayer;
import polis.game.WorldGenAdapter;
import polis.game.WorldSetupAdapter;
import polis.lobby.LobbySettings;
import polis.lobby.LobbyState;
import polis.net.SteamNode;
import polis.session.LobbySession;
import polis.session.SetupSession;
import polis.setup.TitlesMode;
import util.colors.GCOLOR;
import util.gui.misc.GText;
import util.gui.panel.GPanel;
import util.gui.table.GScrollable;
import view.menu.MenuScreen;

/**
 * Polis: the lobby: who is in it, the settings, Start Lobby for the host, Leave (spec §5, lobby step 4).
 * Its texts are rebuilt only when the session reports a change, never while rendering. Once the lobby has started,
 * its session hands over to the setup, and every PC leaves the menu to build the game for the map step when the
 * host's first build arrives (setup-map-step.md §3).
 */
final class MpScreenLobby extends GUI.Shadower implements SC {

	/** The line over the game-files code: every PC in the lobby runs the same build or can't join (spec §5, lobby step 6). */
	private static final String FILES_LINE = "Match the game-files code with your friends.";

	private final MpMenu mp;
	private LobbySession session;
	/** The playtest log while the lobby is open (SOS-246); the setup carries its file on from the start. */
	private MpLobbyLog log;
	/** The host's Steam lobby, for invites; null over direct IP and on joining PCs. */
	private SteamNode steam;
	private String shownSteamFailure;
	private SetupSession setup;
	private WorldGenAdapter world;
	private int shownChanges = -1;
	private int shownPlayers;
	private int openSeats;
	private int localRow;
	private final GText openSeat = new GText(UI.FONT().M, 24);
	private final GText[] rows = new GText[LobbySettings.MAX_PLAYERS];
	private final GText settings = new GText(UI.FONT().M, 160);
	private final GText status = new GText(UI.FONT().M, 2048);
	/** This PC's game files code, every PC of the lobby's (SOS-159); and the unsupported mods' warning, if any. */
	private final GText files = new GText(UI.FONT().M, 64);
	private final GText unsupported = new GText(UI.FONT().M, 1024);
	private final CLICKABLE start;
	private final MpChatBox chat;
	private final int detailWidth;
	private final List<DetailLine> detailLines = new ArrayList<>();
	private final GScrollable details;

	private record DetailLine(CharSequence text, COLOR color) {
	}
	/** Asks before leaving, over the lobby, which takes no clicks meanwhile: a stray click shouldn't drop a player out. */
	private final GuiSection leaveAsk = new GuiSection();
	private final GText leaveQuestion = new GText(UI.FONT().H2, 64);
	private boolean askingLeave;

	MpScreenLobby(MpMenu mp) {
		this.mp = mp;
		MpMenuScreen screen = new MpMenuScreen("lobby") {
			@Override
			protected void back() {
				askLeave();
			}
		};
		start = new MpMenuScreen.Action("start lobby") {
			@Override
			protected void clickA() {
				if (session.canStart())
					session.start();
			}

			@Override
			protected void renAction() {
				activeSet(session != null && session.canStart());
			}
		};
		screen.addButt(start);
		screen.addButt(gap());
		screen.addButt(new MpMenuScreen.Action("invite Steam friends") {
			@Override
			protected void clickA() {
				if (steam != null)
					steam.invite();
			}

			@Override
			protected void renAction() {
				activeSet(steam != null && steam.lobby() != 0 && setup == null);
			}
		});
		screen.addButt(gap());
		screen.addButt(new MpMenuScreen.Action("leave") {
			@Override
			protected void clickA() {
				askLeave();
			}
		});
		add(screen);
		leaveAsk.add(new MpMenuScreen.Action("confirm") {
			@Override
			protected void clickA() {
				askingLeave = false;
				leave();
			}
		});
		leaveAsk.addRightC(80, new MpMenuScreen.Action("cancel") {
			@Override
			protected void clickA() {
				askingLeave = false;
			}
		});
		leaveAsk.body().centerIn(C.DIM());

		files.add("Game files: ").add(mp.builds.files().code());
		List<String> others = mp.builds.files().unsupported();
		if (!others.isEmpty())
			unsupported.add("Unsupported mods: ").add(String.join(", ", others))
					.add(". They may cause crashes, desyncs and other problems in multiplayer.");

		int rowH = UI.FONT().M.height() + 4;
		int lineH = UI.FONT().M.height();
		RENDEROBJ playersHead = MpMenu.heading("players");
		MpLobbyLayout layout = MpLobbyLayout.fit(MenuScreen.inner.width(), MenuScreen.inner.height(),
				playersHead.body().height(), rowH, rows.length, lineH, MpChatBox.controlsHeight());
		for (int i = 0; i < rows.length; i++)
			rows[i] = new GText(UI.FONT().M, 64).setMaxWidth(layout.playersWidth() - 16);

		GuiSection roster = new GuiSection();
		roster.add(playersHead);
		roster.addDown(MpLobbyLayout.HEADING_GAP, new RENDEROBJ.RenderImp(layout.playersWidth(), layout.rosterHeight()) {
			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				int y = body.y1();
				for (int i = 0; i < shownPlayers + (openSeats > 0 ? 1 : 0); i++, y += rowH) {
					int x = body.x1();
					if (i < shownPlayers)
						CoopChrome.GOLD.render(r, x, x + 4, y + 6, y + 10);
					(i < shownPlayers && i != localRow ? CoopChrome.PARCHMENT : CoopChrome.GOLD).bind();
					UI.FONT().M.renderIn(r, x + 12, y, DIR.W, i < shownPlayers ? rows[i] : openSeat,
							body.width() - 16, rowH - 2, 1.0);
					COLOR.unbind();
					CoopChrome.RULE.render(r, x, body.x2(), y + rowH - 2, y + rowH - 1);
				}
			}
		});

		// Preserve long refusal and mod-warning messages in a scrollable settings column.
		detailWidth = layout.gameWidth() - 32; // space for the vanilla scrollbar
		Scrollable.ScrollRow[] detailRows = new Scrollable.ScrollRow[layout.rosterHeight() / lineH];
		for (int i = 0; i < detailRows.length; i++)
			detailRows[i] = new DetailRow(detailWidth, lineH);
		details = new GScrollable(detailRows) {
			@Override
			public int nrOFEntries() {
				return detailLines.size();
			}
		};
		GuiSection game = new GuiSection();
		game.add(MpMenu.heading("this game"));
		game.addDown(MpLobbyLayout.HEADING_GAP, details.getView());
		GuiSection columns = new GuiSection();
		columns.add(roster);
		columns.add(game, roster.body().x2() + MpLobbyLayout.COLUMNS_GAP, roster.body().y1());

		GuiSection content = new GuiSection();
		content.add(columns);
		content.addDown(MpLobbyLayout.CHAT_GAP / 2, MpMenu.rule(layout.width()));
		content.addDown(MpLobbyLayout.CHAT_GAP / 2 - 1, MpMenu.heading("chat"));
		chat = new MpChatBox(layout.width(), layout.chatRows(), this::say);
		content.addDown(MpLobbyLayout.HEADING_GAP, chat);
		content.body().centerIn(MenuScreen.inner);
		add(new GPanel(content.body()));
		add(content);
	}

	private final class DetailRow extends RENDEROBJ.RenderImp implements Scrollable.ScrollRow {

		private int index;

		DetailRow(int width, int height) {
			super(width, height);
		}

		@Override
		public void init(int index) {
			this.index = index;
		}

		@Override
		public void render(SPRITE_RENDERER r, float ds) {
			DetailLine line = detailLines.get(index);
			line.color().bind();
			UI.FONT().M.render(r, line.text(), body.x1(), body.y1());
			COLOR.unbind();
		}
	}

	private void detail(CharSequence text, COLOR color) {
		for (CharSequence line : UI.FONT().M.getRows(text, detailWidth))
			detailLines.add(new DetailLine(line, color));
	}

	private void refreshDetails() {
		detailLines.clear();
		detail(settings, CoopChrome.PARCHMENT);
		detail(FILES_LINE, CoopChrome.PARCHMENT);
		detail(files, CoopChrome.PARCHMENT);
		detail(status, CoopChrome.PARCHMENT);
		if (unsupported.length() > 0)
			detail(unsupported, GCOLOR.T().WARNING);
		details.set(details.get());
	}

	private void say(String text) {
		if (setup != null)
			setup.say(text);
		else if (session != null)
			session.say(text);
	}

	/** Extra room between the bottom buttons: their names are long, and the menu's own gap runs them together. */
	private static RENDEROBJ gap() {
		return new RENDEROBJ.RenderImp(24, 1) {
			@Override
			public void render(SPRITE_RENDERER r, float ds) {
			}
		};
	}

	void open(LobbySession s, SteamNode steamLobby, MpLobbyLog lobbyLog) {
		session = s;
		log = lobbyLog;
		steam = steamLobby;
		shownSteamFailure = null;
		setup = null;
		shownChanges = -1;
		start.visableSet(s.isHost());
		askingLeave = false;
		chat.show(s.chat());
		refresh();
	}

	/** Leave and Escape come here. A lobby already closed has nothing to leave: it goes back at once. */
	private void askLeave() {
		if (session == null || session.state() == LobbyState.CLOSED) {
			leave();
			return;
		}
		leaveQuestion.clear().add(session.isHost() ? "Leave and close the lobby for every player?" : "Leave the lobby?");
		leaveQuestion.adjustWidth();
		askingLeave = true;
	}

	@Override
	public void render(SPRITE_RENDERER r, float ds) {
		super.render(r, ds);
		if (!askingLeave)
			return;
		OPACITY.O75.bind();
		COLOR.BLACK.render(r, 0, C.WIDTH(), 0, C.HEIGHT());
		OPACITY.unbind();
		int x = C.WIDTH() / 2;
		int width = Math.max(leaveQuestion.width(), leaveAsk.body().width()) + 72;
		int y = leaveAsk.body().y1() - 82;
		int bottom = leaveAsk.body().y2() + 24;
		COLOR.BLACK.render(r, x - width / 2, x + width / 2, y, bottom);
		CoopChrome.RULE.renderFrame(r, x - width / 2, x + width / 2, y, bottom, 0, 2);
		leaveQuestion.color(CoopChrome.PARCHMENT);
		leaveQuestion.renderC(r, x, leaveAsk.body().y1() - 60);
		leaveAsk.render(r, ds);
	}

	@Override
	public boolean click() {
		return askingLeave ? leaveAsk.click() : super.click();
	}

	/** Called every frame by the menu's update; applies network events and refreshes the texts on change. */
	@Override
	public boolean hover(COORDINATE mCoo) {
		chat.wheel();
		if (setup != null) {
			updateSetup();
		} else if (session != null) {
			session.update();
			log.frame();
			refresh();
			steamFailure();
			if (mp.autopilot != null)
				mp.autopilot.lobby(session, this::previewLeave);
			if (session != null && session.state() == LobbyState.STARTED)
				startSetup();
		}
		return askingLeave ? leaveAsk.hover(mCoo) : super.hover(mCoo);
	}

	/** The test autopilot's GUI preview: shows Leave's prompt or takes it away. */
	private void previewLeave(boolean show) {
		if (show && session != null && session.state() != LobbyState.CLOSED)
			askLeave();
		else
			askingLeave = false;
	}

	/** Steam couldn't start or create the lobby: the reason replaces the status, once. */
	private void steamFailure() {
		String failure = steam == null ? null : steam.failure();
		if (failure == null || failure.equals(shownSteamFailure))
			return;
		shownSteamFailure = failure;
		status.clear().add(failure);
		refreshDetails();
	}

	/** The lobby has started: its connection and players go to the setup; the host starts the first build. */
	private void startSetup() {
		world = new WorldGenAdapter();
		setup = session.handOver(world, new WorldSetupAdapter());
		if (setup.isHost() && !setup.fromSave()) // co-op from a save has no map to build (spec §5 Co-op)
			setup.build(mp.prefs.mapSize);
	}

	/** Until the first build arrives; then this PC leaves the menu the way vanilla starts a game. */
	private void updateSetup() {
		setup.update();
		if (setup.closed()) {
			if (!status.equals(setup.closedReason())) {
				status.clear().add(setup.closedReason());
				refreshDetails();
			}
			return;
		}
		if (setup.candidate()) {
			// co-op (spec §5 Co-op): this PC joins the running game; it loads the host's game once all of it is here
			byte[] save = setup.takeWorld();
			if (save != null)
				leaveMenu(new MpWorldLoad(setup, save));
			return;
		}
		if (setup.fromSave()) {
			// co-op from a save (spec §5 Co-op): every PC loads the host's save once its slot map and the save are here
			byte[] save = setup.factions() != null && setup.factions().initialized() ? setup.takeWorld() : null;
			if (save != null)
				leaveMenu(new MpWorldLoad(setup, save));
			return;
		}
		if (setup.step().pendingBuild() == 0)
			return;
		leaveMenu(new MpGameBuild(setup, world, mp.mapSizeMemory()));
	}

	private void leaveMenu(snake2d.CORE_STATE.Constructor next) {
		log = null; // the setup carries the file on
		askingLeave = false;
		session = null;
		steam = null;
		setup = null;
		world = null;
		shownPlayers = 0;
		mp.menu.start(next);
	}

	private void refresh() {
		if (session.changes() == shownChanges)
			return;
		shownChanges = session.changes();
		session.chat().roster(session.players());

		List<LobbyPlayer> players = session.players();
		shownPlayers = players.size();
		localRow = -1;
		for (int i = 0; i < shownPlayers; i++) {
			LobbyPlayer p = players.get(i);
			rows[i].clear().add(p.name());
			if (p.host())
				rows[i].add("  (host)");
			if (p.id() == session.localPlayerId()) {
				rows[i].add("  (you)");
				localRow = i;
			}
		}

		settings.clear();
		LobbySettings ls = session.settings();
		openSeats = ls == null ? 0 : ls.maxPlayers() - shownPlayers;
		openSeat.clear();
		if (openSeats == 1)
			openSeat.add("Open seat");
		else if (openSeats > 1)
			openSeat.add(openSeats).add(" open seats");
		if (ls != null)
			settings.add(mp.modes.name(ls.difficulty())).add(",  ").add(shownPlayers).add(" / ").add(ls.maxPlayers()).add(" players");
		if (ls != null && ls.fromSave() != null)
			settings.add(" from the save ").add(ls.fromSave());
		if (ls != null && ls.titles() != TitlesMode.NONE)
			settings.add(",  titles: ").add(ls.titles().label);

		status.clear();
		switch (session.state()) {
			case CONNECTING -> status.add("Connecting to the host...");
			case OPEN -> status.add(session.running()
					? "The game is under way. The host is asked whether you can join it and play the city together."
					: !session.isHost() ? "Waiting for the host to start."
					: session.canStart() ? "Start the lobby when everyone is in." : "Waiting for a second player.");
			case STARTED -> status.add(session.running() ? "The host lets you in. Getting the host's game..."
					: "The lobby has started. Building the game for the map...");
			case CLOSED -> status.add(session.closedReason());
		}
		refreshDetails();
	}

	private void leave() {
		if (setup != null) {
			setup.leave();
			MpLobbyLog.left(setup, "Leave in the lobby screen" + (setup.closedReason() == null ? "" : ": " + setup.closedReason()));
		} else if (session != null) {
			session.leave();
			log.close("Leave: " + session.closedReason());
		}
		log = null;
		setup = null;
		session = null;
		steam = null;
		shownPlayers = 0;
		mp.menu.switchScreen(mp.main);
	}

	@Override
	public boolean back(Menu menu) {
		if (askingLeave)
			askingLeave = false;
		else
			askLeave();
		return true;
	}
}
