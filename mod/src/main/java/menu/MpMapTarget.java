package menu;

import java.util.function.Consumer;

import polis.session.SetupSession;
import settlement.main.SETT;
import snake2d.SPRITE_RENDERER;
import util.gui.misc.GBox;
import view.main.VIEW;
import view.subview.GameWindow;
import view.tool.Tool;
import view.tool.ToolManager;
import world.WORLD;

/** One-shot map selection through the game's exclusive city or world tool, and local camera navigation. */
final class MpMapTarget {

	record Tile(boolean world, int x, int y) {}

	enum Use {
		PING, SAVED_MARKER
	}

	private final SetupSession setup;
	private TileTool tool;

	MpMapTarget(SetupSession setup) {
		this.setup = setup;
	}

	static boolean available(SetupSession setup) {
		return setup.playing() && !setup.closed() && (VIEW.s().isActive() || VIEW.world().isActive());
	}

	static void goTo(boolean world, int x, int y) {
		if (world) {
			if (!VIEW.world().isActive())
				VIEW.world().activate();
			VIEW.world().window.centerAtTile(x, y);
		} else {
			if (!VIEW.s().isActive())
				VIEW.s().activate();
			VIEW.s().getWindow().centerAtTile(x, y);
		}
	}

	void arm(Use use, CharSequence instruction, Consumer<Tile> chosen) {
		if (!available(setup))
			return;
		cancel();
		boolean world = VIEW.world().isActive();
		ToolManager manager = world ? VIEW.world().tools : VIEW.s().tools;
		tool = new TileTool(manager, use, world, instruction, chosen);
		manager.set(tool);
	}

	boolean armed(Use use) {
		if (tool != null && (!tool.isActivated() || !available(setup) || tool.world != VIEW.world().isActive()))
			cancel();
		return tool != null && tool.use == use;
	}

	void cancel() {
		if (tool != null && tool.isActivated())
			tool.deactivate();
		tool = null;
	}

	private final class TileTool extends Tool {

		private final boolean world;
		private final Use use;
		private final CharSequence instruction;
		private final Consumer<Tile> chosen;

		TileTool(ToolManager manager, Use use, boolean world, CharSequence instruction, Consumer<Tile> chosen) {
			super(manager);
			this.use = use;
			this.world = world;
			this.instruction = instruction;
			this.chosen = chosen;
		}

		@Override
		protected void updateHovered(float ds, GameWindow window) {
		}

		@Override
		protected void renderHovered(SPRITE_RENDERER r, float ds, GameWindow window, GBox box) {
			box.textL(instruction);
		}

		@Override
		protected void click(GameWindow window) {
			int x = window.tile().x();
			int y = window.tile().y();
			if (!available(setup) || world != VIEW.world().isActive()
					|| !window.view().holdsPoint(VIEW.mouse().x(), VIEW.mouse().y())
					|| (world ? !WORLD.IN_BOUNDS(x, y) : !SETT.IN_BOUNDS(x, y)))
				return;
			cancel();
			chosen.accept(new Tile(world, x, y));
		}
	}
}
