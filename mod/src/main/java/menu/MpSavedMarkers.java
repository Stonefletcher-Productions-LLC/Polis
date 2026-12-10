package menu;

import java.util.List;

import init.sprite.UI.UI;
import polis.campaign.MapMarker;
import polis.campaign.MapMarker.Symbol;
import polis.game.CoopChrome;
import polis.session.SetupSession;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.gui.GuiSection;
import snake2d.util.gui.clickable.CLICKABLE;
import snake2d.util.gui.clickable.Scrollable;
import snake2d.util.gui.renderable.RENDEROBJ;
import snake2d.util.sprite.SPRITE;
import util.gui.misc.GButt;
import util.gui.misc.GText;
import util.gui.table.GScrollable;

/** The shared campaign markers and their symbol and label editor. */
final class MpSavedMarkers extends MpWindow {

	private static final int WIDTH = 560;
	private static final int VISIBLE_ROWS = 5;
	private static final int GAP = 8;

	private final SetupSession setup;
	private final MpMapTarget target;
	private final MpChatField labelField;
	private final GText editorTitle = new GText(UI.FONT().M, 48);
	private final GText mapPosition = new GText(UI.FONT().M, 32);
	private int selectedId;
	private Symbol symbol = Symbol.FLAG;

	static boolean canPlace(SetupSession setup) {
		return MpMapTarget.available(setup) && setup.markers().size() < MapMarker.MAX_MARKERS;
	}

	static void arm(SetupSession setup, MpMapTarget target, Symbol symbol, String text) {
		target.arm(MpMapTarget.Use.SAVED_MARKER, "Click a tile to place the marker. Right-click to cancel.", tile ->
				setup.saveMarker(new MapMarker(0, tile.world(), tile.x(), tile.y(), symbol, text)));
	}

	static GButt.ButtPanel button(SetupSession setup, MpMapTarget target) {
		return new GButt.ButtPanel("Saved Markers") {
			private MpSavedMarkers window;

			@Override
			protected void renAction() {
				activeSet(setup.playing() && !setup.closed());
			}

			@Override
			protected void clickA() {
				if (window != null && window.isActivated()) {
					window.close();
					return;
				}
				target.cancel();
				window = new MpSavedMarkers(setup, target);
				window.open();
			}
		};
	}

	private MpSavedMarkers(SetupSession setup, MpMapTarget target) {
		super("Saved Markers");
		this.setup = setup;
		this.target = target;
		Scrollable.ScrollRow[] rows = new Scrollable.ScrollRow[VISIBLE_ROWS];
		for (int i = 0; i < rows.length; i++)
			rows[i] = new MarkerRow();
		GScrollable list = new GScrollable(rows) {
			@Override
			public int nrOFEntries() {
				return setup.markers().size();
			}
		};
		inner.add(list.getView());
		inner.addDown(8, new RENDEROBJ.RenderImp(WIDTH, UI.FONT().M.height()) {
			@Override
			public void render(SPRITE_RENDERER r, float ds) {
				if (setup.markers().isEmpty()) {
					COLOR.WHITE65.bind();
					UI.FONT().M.render(r, "No campaign markers yet.", body.x1(), body.y1());
					COLOR.unbind();
				}
			}
		});
		inner.addDown(8, editorTitle);
		GuiSection symbols = new GuiSection();
		for (Symbol choice : Symbol.values()) {
			GButt.ButtPanel button = new GButt.ButtPanel(MpMarkerSymbols.name(choice)) {
				@Override
				protected void renAction() {
					selectedSet(symbol == choice);
				}

				@Override
				protected void clickA() {
					symbol = choice;
				}
			}.icon(new SPRITE.Imp(18) {
				@Override
				public void render(SPRITE_RENDERER r, int x1, int x2, int y1, int y2) {
					MpMarkerSymbols.draw(r, choice, (x1 + x2) / 2, (y1 + y2) / 2, 2);
				}
			});
			if (symbols.elements().isEmpty())
				symbols.add(button);
			else
				symbols.addRightC(GAP, button);
		}
		inner.addDown(6, symbols);
		labelField = new MpChatField(WIDTH, MapMarker.MAX_LABEL, "Optional marker label", this::submit);
		inner.addDown(8, labelField);

		GuiSection actions = new GuiSection();
		actions.add(new GButt.ButtPanel("Place new") {
			@Override
			protected void renAction() {
				activeSet(canPlace(setup));
			}

			@Override
			protected void clickA() {
				place(labelField.text());
			}
		});
		actions.addRightC(GAP, new GButt.ButtPanel("Save changes") {
			@Override
			protected void renAction() {
				activeSet(selected() != null);
			}

			@Override
			protected void clickA() {
				saveChanges(labelField.text());
			}
		});
		actions.addRightC(GAP, new GButt.ButtPanel("Go to") {
			@Override
			protected void renAction() {
				activeSet(MpMapTarget.available(setup) && selected() != null);
			}

			@Override
			protected void clickA() {
				MapMarker marker = selected();
				if (marker != null && MpMapTarget.available(setup)) {
					close();
					MpMapTarget.goTo(marker.world(), marker.x(), marker.y());
				}
			}
		});
		actions.addRightC(GAP, new GButt.ButtPanel("Remove") {
			@Override
			protected void renAction() {
				activeSet(selected() != null);
			}

			@Override
			protected void clickA() {
				MapMarker marker = selected();
				if (marker != null) {
					setup.removeMarker(marker.id());
					edit(null);
				}
			}
		});
		actions.addRightC(GAP, new GButt.ButtPanel("Close") {
			@Override
			protected void clickA() {
				close();
			}
		});
		inner.addDown(8, actions);
		edit(null);
	}

	@Override
	void frame() {
		if (setup.closed())
			close();
		else if (selectedId > 0 && selected() == null)
			edit(null);
	}

	@Override
	protected void deactivateAction() {
		labelField.unfocus();
	}

	private void edit(MapMarker marker) {
		selectedId = marker == null ? 0 : marker.id();
		symbol = marker == null ? Symbol.FLAG : marker.symbol();
		labelField.set(marker == null ? "" : marker.label());
		editorTitle.clear().add(marker == null ? "New marker" : "Edit marker");
	}

	private MapMarker selected() {
		if (selectedId == 0)
			return null;
		List<MapMarker> markers = setup.markers();
		for (int i = 0; i < markers.size(); i++)
			if (markers.get(i).id() == selectedId)
				return markers.get(i);
		return null;
	}

	private void submit(String text) {
		labelField.set(text);
		if (selectedId == 0)
			place(text);
		else
			saveChanges(text);
	}

	private void place(String text) {
		if (!canPlace(setup))
			return;
		close();
		arm(setup, target, symbol, text);
	}

	private void saveChanges(String text) {
		MapMarker marker = selected();
		if (marker == null)
			return;
		MapMarker updated = new MapMarker(marker.id(), marker.world(), marker.x(), marker.y(), symbol, text);
		setup.saveMarker(updated);
		labelField.set(updated.label());
	}

	private final class MarkerRow extends CLICKABLE.ClickableAbs implements Scrollable.ScrollRow {

		private int index = -1;

		MarkerRow() {
			super(WIDTH - 24, UI.FONT().M.height() + 12);
		}

		@Override
		public void init(int index) {
			this.index = index;
		}

		private MapMarker marker() {
			List<MapMarker> markers = setup.markers();
			return index >= 0 && index < markers.size() ? markers.get(index) : null;
		}

		@Override
		protected void renAction() {
			MapMarker marker = marker();
			activeSet(marker != null);
			selectedSet(marker != null && marker.id() == selectedId);
		}

		@Override
		protected void clickA() {
			MapMarker marker = marker();
			if (marker != null)
				edit(marker.id() == selectedId ? null : marker);
		}

		@Override
		protected void render(SPRITE_RENDERER r, float ds, boolean isActive, boolean isSelected, boolean isHovered) {
			MapMarker marker = marker();
			if (marker == null)
				return;
			if (isSelected || isHovered)
				(isSelected ? CoopChrome.GOLD : CoopChrome.RULE).renderFrame(r, body, 0, 1);
			MpMarkerSymbols.draw(r, marker.symbol(), body.x1() + 16, body.cY(), 2);
			String name = marker.label().isEmpty() ? MpMarkerSymbols.name(marker.symbol()) : marker.label();
			int top = body.cY() - UI.FONT().M.height() / 2;
			COLOR.WHITE100.bind();
			UI.FONT().M.renderCropped(r, name, body.x1() + 34, top, body.width() - 176);
			COLOR.WHITE65.bind();
			mapPosition.clear().add(marker.world() ? "World " : "City ").add(marker.x()).add(", ").add(marker.y());
			mapPosition.render(r, body.x2() - 120, top);
			COLOR.unbind();
		}
	}
}
