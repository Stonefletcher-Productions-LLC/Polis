package menu;

/** Allocation inside the vanilla menu frame, in logical UI pixels. */
record MpLobbyLayout(int width, int playersWidth, int gameWidth, int rosterHeight, int chatRows) {

	static final int INSET = 36;
	static final int COLUMNS_GAP = 24;
	static final int HEADING_GAP = 6;
	static final int CHAT_GAP = 24;
	private static final int MAX_CHAT_ROWS = 6;

	static MpLobbyLayout fit(int frameWidth, int frameHeight, int headingHeight, int playerRowHeight,
			int maxPlayers, int chatLineHeight, int chatControlsHeight) {
		int width = frameWidth - 2 * INSET;
		int columnsWidth = width - COLUMNS_GAP;
		int playersWidth = columnsWidth * 45 / 100;
		int rosterHeight = playerRowHeight * maxPlayers;
		int chatHeight = frameHeight - 2 * INSET - 2 * (headingHeight + HEADING_GAP)
				- CHAT_GAP - rosterHeight - chatControlsHeight;
		int chatRows = Math.clamp(chatHeight / chatLineHeight, 0, MAX_CHAT_ROWS);
		return new MpLobbyLayout(width, playersWidth, columnsWidth - playersWidth, rosterHeight, chatRows);
	}
}
