package menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MpLobbyLayoutTest {

	@Test
	void theVanillaFrameFitsEightPlayerRowsAndKeepsChatBelowThem() {
		int width = 1150;
		int height = 568;
		int heading = 25;
		int rosterRow = 28;
		int line = 24;
		int controls = 40;
		MpLobbyLayout layout = MpLobbyLayout.fit(width, height, heading, rosterRow, 8, line, controls);
		assertEquals(width - 2 * MpLobbyLayout.INSET, layout.width());
		assertEquals(layout.width(), layout.playersWidth() + MpLobbyLayout.COLUMNS_GAP + layout.gameWidth());
		assertEquals(8 * rosterRow, layout.rosterHeight());
		assertEquals(6, layout.chatRows());
		assertFits(height, heading, line, controls, layout);
	}

	@Test
	void tallerTextReducesChatRowsWithoutReducingTheRosterOrFont() {
		int height = 568;
		int heading = 32;
		int rosterRow = 32;
		int line = 28;
		int controls = 44;
		MpLobbyLayout layout = MpLobbyLayout.fit(1150, height, heading, rosterRow, 8, line, controls);
		assertEquals(8 * rosterRow, layout.rosterHeight());
		assertEquals(3, layout.chatRows());
		assertFits(height, heading, line, controls, layout);
	}

	private static void assertFits(int height, int heading, int line, int controls, MpLobbyLayout layout) {
		int used = 2 * (MpLobbyLayout.INSET + heading + MpLobbyLayout.HEADING_GAP)
				+ layout.rosterHeight() + MpLobbyLayout.CHAT_GAP + layout.chatRows() * line + controls;
		assertTrue(used <= height);
	}
}
