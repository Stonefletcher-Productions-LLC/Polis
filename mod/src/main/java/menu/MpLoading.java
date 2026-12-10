package menu;

import init.constant.C;

import sosdet.OwnBattle;
import polis.game.EnginePlay;
import polis.lobby.LobbyPlayer;
import polis.session.Loading;
import polis.session.SetupSession;

/**
 * Polis: the loading window on screen (SOS-158), in the setup's screens and in the game. In the game it also opens
 * the window for each freeze the lockstep announces, on every PC at the same step, so it is up before the freeze: a
 * battle's load and end. The host closes it on every PC once every PC has passed the freeze step.
 * Setup's windows open and close in the session. Per frame: it allocates only when a window opens.
 */
public final class MpLoading {

	private final SetupSession setup;
	/** Null in the setup's screens, which only draw the window. */
	private final EnginePlay engine;
	/** The other PCs, as of {@link #seenChanges}. */
	private int[] peers = new int[0];
	private int seenChanges = -1;
	private Loading.Window drawn;
	private MpLoadingWindow window;

	/** The setup's screens: the window only. */
	public MpLoading(SetupSession setup) {
		this(setup, null);
	}

	MpLoading(SetupSession setup, EnginePlay engine) {
		this.setup = setup;
		this.engine = engine;
	}

	/** Once per frame, after the session's update. */
	public void frame() {
		if (engine != null && setup.playing() && engine.active()) {
			players();
			freezesAhead();
			if (setup.isHost())
				closeWhenPassed();
		}
		show(setup.loading().shown());
	}

	private void players() {
		if (setup.changes() == seenChanges)
			return;
		seenChanges = setup.changes();
		peers = MpPlay.otherPcs(setup);
	}

	/**
	 * The freezes every PC knows of from the lockstep, each opened once, before its step. The text is made only when a
	 * window is new, so a frame with nothing new allocates nothing.
	 */
	private void freezesAhead() {
		long ahead = engine.battleAhead();
		if (ahead >= 0 && isNew(Loading.Kind.BATTLE_START, ahead))
			open(Loading.Kind.BATTLE_START, ahead, "A battle is loading." + WAIT);
		OwnBattle b = engine.battle();
		if (b != null && b.awaiting() && isNew(Loading.Kind.BATTLE_START, b.step))
			open(Loading.Kind.BATTLE_START, b.step, name(b.human) + "'s battle is loading." + WAIT);
		long end = engine.battleEndAhead(); // a battle every PC runs ends as its panel's Close applies (SOS-169)
		if (end >= 0 && isNew(Loading.Kind.BATTLE_END, end))
			open(Loading.Kind.BATTLE_END, end, "The battle is over; every player returns to the world map." + WAIT);
	}

	private static final String WAIT = " Every player's game waits until each PC is done.";

	private boolean isNew(Loading.Kind kind, long step) {
		Loading l = setup.loading();
		return !l.isOpen(kind, step) && !l.wasClosed(kind, step);
	}

	private void open(Loading.Kind kind, long step, String text) {
		setup.announceLoading(kind, step, text, true);
	}

	private String name(int slot) {
		for (LobbyPlayer p : setup.players())
			if (setup.factions().slotOf(p.id()) == slot)
				return p.name();
		return "A player";
	}

	/**
	 * Host: a play window closes on every PC once this PC and every other has run past its step.
	 */
	private void closeWhenPassed() {
		Loading.Window w = setup.loading().shown();
		if (w == null || w.kind() == Loading.Kind.WORLD_GENERATION || w.kind() == Loading.Kind.WORLD_INITIALIZATION)
			return;
		long past = w.key();
		if (engine.step() <= past)
			return;
		for (int pc : peers)
			if (engine.peerStep(pc) <= past)
				return;
		setup.announceLoading(w.kind(), w.key(), "", false);
	}

	/**
	 * The step at which the window's freeze comes, for a test's screenshot that must come before it: the window's key,
	 * which is the step the freeze comes at.
	 */
	long freezeStep(Loading.Window w) {
		return w.key();
	}

	/** Draws the model's window; again after a whole-game load, which brings a new screen. */
	private void show(Loading.Window w) {
		if (w == drawn && (w == null || window.isActivated()))
			return;
		if (window != null && window.isActivated())
			window.close();
		drawn = w;
		window = null;
		if (w == null)
			return;
		window = new MpLoadingWindow(w);
		window.open();
		window.moveTop(C.DIM().height() / 6); // above the game's own messages, which open in the middle
	}
}
