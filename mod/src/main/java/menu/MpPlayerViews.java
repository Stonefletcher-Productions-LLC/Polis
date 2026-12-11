package menu;

import init.sprite.UI.UI;
import polis.lobby.LobbyPlayer;
import polis.session.SetupSession;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.gui.clickable.CLICKABLE;
import snake2d.util.gui.clickable.Scrollable.ScrollRow;
import util.colors.GCOLOR;
import util.gui.misc.GButt;
import util.gui.table.GScrollable;

/** Player names jump to a view once. The Follow button keeps that camera linked. */
final class MpPlayerViews extends MpWindow {

	private final SetupSession setup;
	private final MpFollowPlayer cameras;

	static GButt.ButtPanel button(SetupSession setup, MpFollowPlayer cameras) {
		return new GButt.ButtPanel("Player Views") {
			private MpPlayerViews window;

			@Override
			protected void renAction() {
				activeSet(cameras.available());
				selectedSet(cameras.followed() >= 0);
			}

			@Override
			protected void clickA() {
				if (window != null && window.isActivated()) {
					window.close();
				} else if (cameras.available()) {
					window = new MpPlayerViews(setup, cameras);
					window.open();
				}
			}
		};
	}

	private MpPlayerViews(SetupSession setup, MpFollowPlayer cameras) {
		super("Player Views");
		this.setup = setup;
		this.cameras = cameras;
		ScrollRow[] rows = new ScrollRow[Math.min(5, setup.players().size())];
		for (int i = 0; i < rows.length; i++)
			rows[i] = new PlayerRow();
		GScrollable list = new GScrollable(rows) {
			@Override
			public int nrOFEntries() {
				return setup.players().size();
			}
		};
		inner.add(list.getView());
		inner.addDown(8, new GButt.ButtPanel("Stop following") {
			@Override
			protected void renAction() {
				activeSet(cameras.followed() >= 0);
			}

			@Override
			protected void clickA() {
				cameras.stop();
				close();
			}
		});
		inner.addRightC(8, new GButt.ButtPanel("Close") {
			@Override
			protected void clickA() {
				close();
			}
		});
	}

	@Override
	void frame() {
		if (!cameras.available())
			close();
	}

	private final class PlayerRow extends ScrollRow.ScrollRowImp {

		private int index;

		PlayerRow() {
			GButt.ButtPanel follow = new GButt.ButtPanel("Follow", 104) {
				@Override
				protected void renAction() {
					activeSet(canView());
					selectedSet(playerId() == cameras.followed() && cameras.followed() >= 0);
				}

				@Override
				protected void clickA() {
					if (cameras.view(playerId(), true))
						close();
				}
			};
			follow.hoverInfoSet("Follow this player until you move your own camera.");
			CLICKABLE.ClickableAbs name = new CLICKABLE.ClickableAbs(244, follow.body().height()) {
				@Override
				protected void renAction() {
					activeSet(canView());
				}

				@Override
				protected void clickA() {
					if (cameras.view(playerId(), false))
						close();
				}

				@Override
				protected void render(SPRITE_RENDERER r, float ds, boolean active, boolean selected, boolean hovered) {
					LobbyPlayer player = player();
					if (player == null)
						return;
					GCOLOR.UI().bg(active, selected, hovered).render(r, body);
					(active ? COLOR.WHITE100 : COLOR.WHITE65).bind();
					UI.FONT().M.renderCropped(r, player.name(), body.x1() + 8,
							body.cY() - UI.FONT().M.height() / 2, body.width() - 16);
					COLOR.unbind();
				}
			};
			name.hoverInfoSet("Jump to this player's view.");
			add(name);
			addRightC(6, follow);
		}

		@Override
		public void init(int index) {
			this.index = index;
		}

		private LobbyPlayer player() {
			return index < setup.players().size() ? setup.players().get(index) : null;
		}

		private int playerId() {
			LobbyPlayer player = player();
			return player == null ? -1 : player.id();
		}

		private boolean canView() {
			int id = playerId();
			return id >= 0 && id != setup.localPlayerId() && cameras.canView(id);
		}
	}
}
