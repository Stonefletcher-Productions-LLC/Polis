package view.world.generator;

import game.faction.FACTIONS;
import snake2d.util.gui.GuiSection;
import snake2d.util.gui.clickable.CLICKABLE;
import snake2d.util.gui.renderable.RENDEROBJ;
import snake2d.util.sets.LIST;
import snake2d.util.sets.LISTE;
import util.gui.misc.GBox;
import util.gui.misc.GButt;
import util.gui.panel.GPanel;
import polis.game.CoopChrome;
import view.tool.PlacableFixedImp;
import view.tool.ToolConfig;
import view.world.generator.tools.UIWorldToolCapitolPlaceInfo;
import world.map.regions.centre.WCentre;

/**
 * Polis: the factions step's location screen (setup-factions-step.md §2): vanilla's capital placer on the world map,
 * as StageCapitol makes it, but placing only sends the host's pick; the world is built later, once, by the host. A spot
 * the engine's rule refuses (the terrain, or 6 tiles from another player's location as this PC knows them) can't be
 * placed, and the tooltip says why. The capital is {@link MpSpotMarks}', drawn from the side panel.
 */
final class MpLocationStage {

	private static final CharSequence TITLE = "Place Capital";
	private static final int HALF = WCentre.TILE_DIM / 2;
	private static final CharSequence LOCKED = "The world is being initialized: locations can't change.";
	private static final CharSequence READY_LOCKED = "You are ready: press Ready again to move your city.";

	private MpLocationStage() {
	}

	static void place(MpFactions f) {
		WorldViewGenerator g = f.g;
		g.reset();
		g.minimap.show();
		f.onLocation = true;

		GuiSection side = f.side(new GButt.ButtPanel("back") {
			@Override
			protected void clickA() {
				MpFactionStage.customize(f);
			}
		}, null);
		GPanel panel = CoopChrome.panel(side.body().width(), side.body().height(), TITLE);
		panel.inner().set(side);
		side.add(panel);
		side.moveLastToBack();
		side.body().moveX1(16).moveY1(64);

		Placer placer = new Placer(f);
		ToolConfig config = new ToolConfig() {
			@Override
			public boolean back() {
				return false;
			}

			@Override
			public void addUI(LISTE<RENDEROBJ> uis) {
				uis.add(side);
			}
		};
		g.tools.place(placer, config);
	}

	/**
	 * The capital placer: a 3x3 square whose centre is the location, as vanilla's (StageCapitol.afterPlaced). On the
	 * terrain there are no road links to name.
	 */
	private static final class Placer extends PlacableFixedImp {

		private final MpFactions f;
		private final UIWorldToolCapitolPlaceInfo info = new UIWorldToolCapitolPlaceInfo();

		Placer(MpFactions f) {
			super(TITLE, 1, 1);
			this.f = f;
		}

		@Override
		public int width() {
			return WCentre.TILE_DIM;
		}

		@Override
		public int height() {
			return WCentre.TILE_DIM;
		}

		@Override
		public void place(int tx, int ty, int rx, int ry) {
			// Nothing on the map: the pick goes to the host in afterPlaced.
		}

		@Override
		public void afterPlaced(int tx1, int ty1) {
			f.placeAt(tx1 + HALF, ty1 + HALF);
		}

		@Override
		public CharSequence placableWhole(int tx1, int ty1) {
			if (f.locked())
				return f.initialized() ? LOCKED : READY_LOCKED;
			return f.setup.locationProblem(tx1 + HALF, ty1 + HALF);
		}

		@Override
		public CharSequence placable(int tx, int ty, int rx, int ry) {
			return null;
		}

		@Override
		public LIST<CLICKABLE> getAdditionalButt() {
			return null;
		}

		@Override
		public void placeInfo(GBox b, int x1, int y1) {
			info.placeInfo(b, x1, y1, FACTIONS.player().race());
		}

	}
}
