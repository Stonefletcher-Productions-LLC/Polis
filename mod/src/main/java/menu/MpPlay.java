package menu;

import java.util.List;

import snake2d.util.misc.ACTION;
import polis.game.EnginePlay;
import polis.game.PlacerCaches;
import polis.game.WorldSetupAdapter;
import polis.lobby.LobbyPlayer;
import polis.session.SetupSession;

/**
 * Polis: the game over the network, once per frame after the game's update, outside the step
 * (game-over-network.md §3): what arrived goes to the engine, and once every PC placed its landing party
 * ({@code Go}) this PC's engine starts and its streams go out every frame. The setup panel shows the state; this does
 * the work, so it runs whatever view or window is open.
 */
final class MpPlay implements ACTION {

	private final SetupSession setup;
	private final EnginePlay engine;
	/** The desync window: it runs the host's choice on every PC. */
	private final MpDesync desync;
	/** The window when a player left: it holds every PC and runs the host's choice (SOS-65). */
	private final MpGone gone;
	/** Test tooling: the autopilot, or null in play. */
	private final MpAutopilot autopilot = MpAutopilot.fromEnv();
	private final MpLog log;
	/** The slots whose capital is invaded, as the log last noted (SOS-143). */
	private final boolean[] invaded = new boolean[game.faction.FACTIONS.MAX()];
	/** Campaign saves: the host's orders, and every PC's save at their step (SOS-64). */
	private final MpSaves saves;
	/** The escape menu's save and quit, and every save that ends the session (SOS-79). */
	private final MpExit exit;
	/** The engine's events as chat lines (SOS-110). */
	private final MpNotices notices;
	/** The pause every PC shares, and who set it (spec §4, SOS-110). */
	private final MpPause pause;
	/** A joining PC's logs and saves on their way to the host (SOS-133). */
	private final MpReports reports;
	/** The loading window during the freezes every PC waits through (SOS-158). */
	private final MpLoading loading;
	/** Hot-join (SOS-190): a PC that joins the running game, and the restart every PC makes for it. */
	private final MpHotJoin hotJoin;
	/** The window when the session closed under this PC's player and no other window says so (spec §11 Host disconnect). */
	private final MpClosed closed;
	/** Co-op: the host's landing, which every PC loads before the game starts (spec §5 Co-op). */
	private final MpCoopStart coopStart;
	/** Co-op: a player who joins the running game, and the hold every PC loads the host's game at for them. */
	private final MpCoopJoin coopJoin;
	/** Whether the next frame runs: not once this PC's engine session ended in play (a Leave, a save that ended it). */
	private final polis.session.PlayGate gate = new polis.session.PlayGate();
	/** Host, co-op: the PCs the pace waits for, as last set; a player who leaves is dropped from it, one who joins added. */
	private int[] pacedPcs = new int[0];

	MpPlay(SetupSession setup, EnginePlay engine, WorldSetupAdapter game, MpLog log, MpSaves saves, MpExit exit, MpReports reports) {
		this.setup = setup;
		this.engine = engine;
		this.desync = new MpDesync(setup, engine, saves);
		this.gone = new MpGone(setup, engine, game, saves);
		this.log = log;
		this.saves = saves;
		this.exit = exit;
		this.notices = new MpNotices(setup, engine);
		this.pause = new MpPause(setup, engine);
		this.reports = reports;
		this.loading = new MpLoading(setup, engine);
		this.hotJoin = new MpHotJoin(setup, game, saves, log, autopilot);
		this.closed = new MpClosed(setup, engine, game);
		this.coopStart = new MpCoopStart(setup, engine, game, log, autopilot);
		this.coopJoin = new MpCoopJoin(setup, engine, game, saves, log, autopilot);
	}

	@Override
	public void exe() {
		// the session ended here, in the last frame or by a button since (a Leave): the game keeps this action until it
		// leaves for the menu, and it does nothing more
		if (!gate.after(setup.playing(), engine.active()))
			return;
		try {
			frame();
		} catch (RuntimeException | Error e) {
			// the mod's per-frame boundary: the playtest log keeps what broke, and the game reports it as before
			log.error("the game over the network failed at step " + (engine.active() ? engine.step() : -1), e);
			if (autopilot != null)
				autopilot.fatal(e); // a test game never leaves the game's error window on the screen
			throw e;
		}
		log.frame(desync, exit);
		if (!gate.after(setup.playing(), engine.active()))
			log.line("this PC's engine session has ended: the game over the network stops here");
	}

	private void frame() {
		if (hotJoin.ended()) { // this session ended for a hot-join restart: only the restart goes on
			hotJoin.frame();
			return;
		}
		if (!setup.closed()) {
			setup.update();
			coopStart.frame();
			if (!setup.playing() && !setup.closed() && setup.factions().started()) {
				pacedPcs = otherPcs(setup);
				engine.start(setup.isHost(), pacedPcs);
				setup.play(engine);
			}
			if (setup.playing() && setup.coop() && setup.isHost() && !java.util.Arrays.equals(otherPcs(setup), pacedPcs)) {
				pacedPcs = otherPcs(setup); // co-op: a player left or joined, and the city plays on with the PCs there
				engine.pace(true, pacedPcs);
				log.line("co-op: the pace waits for PCs " + java.util.Arrays.toString(pacedPcs) + " from step " + engine.step());
			}
			if (setup.playing()) {
				setup.exchange();
				engine.battleFrame();
				invasions();
				notices.frame();
				reports.frame();
			}
		}
		if (setup.playing()) {
			if (!closed.ended()) // the session ended here: the connections it closed are no players gone
				gone.frame();
			if (!gone.ended() && !closed.ended()) { // Return to the last save, other game data, or a close, ended the engine
				desync.frame();
				saves.frame();
				if (setup.coop())
					coopJoin.frame(); // co-op: a join while the game runs, one load for every PC (spec §5 Co-op)
				else
					hotJoin.frame(); // after the saves: the snapshot and the founding save it waits for are done in their frame
				if (hotJoin.ended())
					return;
				exit.frame(); // after the saves: a save that ends the session ends it in the frame it is done
				closed.frame(); // after the exit: a close its window reports, or this PC's own Leave, ended the engine
				if (engine.active())
					pause.frame();
			}
		}
		loading.frame();
		if (engine.active())
			PlacerCaches.stale(); // the room planner's stats move every frame, paused too, as in vanilla
		if (autopilot != null)
			autopilot.game(setup, engine, desync, saves, gone, exit, loading);
	}

	/** An NPC army invades a player's capital (SOS-92 F): the chat tells every player, and the playtest log notes it. */
	private void invasions() {
		long[] n;
		while ((n = engine.invasionNoticeTake()) != null) {
			int slot = (int) n[1];
			String text = invasionText(engine.factionName(slot), engine.factionName((int) n[2]));
			log.line("invasion at step " + n[0] + ": " + text);
			setup.chat().notice(invasionText(notices.name(slot), engine.factionName((int) n[2])));
		}
		List<LobbyPlayer> players = setup.players();
		for (int i = 0; i < players.size(); i++) { // the log notes each invasion's end, as the world reads it (SOS-143)
			int slot = setup.factions().humanSlotOf(players.get(i).id());
			if (slot < 0 || engine.invading(slot) == invaded[slot])
				continue;
			invaded[slot] = !invaded[slot];
			if (!invaded[slot])
				log.line("invasion of " + engine.factionName(slot) + "'s capital over at step " + engine.step());
		}
	}

	/** An NPC army invading a player's capital, as the chat says it (SOS-92 F). */
	private static String invasionText(CharSequence defender, CharSequence invader) {
		return defender + "'s capital is invaded by " + invader + ".";
	}

	/** Every other player's PC: their slots (the host's is any slot when a campaign resumes). */
	static int[] otherPcs(SetupSession setup) {
		List<LobbyPlayer> players = setup.players();
		int[] pcs = new int[players.size() - 1];
		int n = 0;
		for (LobbyPlayer p : players)
			if (p.id() != setup.localPlayerId())
				pcs[n++] = setup.factions().slotOf(p.id());
		return pcs;
	}
}
