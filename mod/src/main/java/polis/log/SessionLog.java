package polis.log;

import java.nio.file.Path;
import java.util.function.Consumer;

import polis.session.Chat;

/**
 * A session's logs on this PC (SOS-246, SOS-248), opened at Host or Join and carried by the lobby and the setup into
 * the game and through a hot-join's restart: the playtest log, and the recorder (null when its file couldn't be made).
 * The sessions only carry it; the menu's classes write and close it. Plain Java.
 */
public final class SessionLog {

    private final PlayLog text;
    private final Recorder recorder;
    private final Path lastSession;
    private final boolean shareReports;
    private int chatLines;

    public SessionLog(PlayLog text, Recorder recorder) {
        this(text, recorder, null, false);
    }

    /**
     * {@code lastSession}: the recorder's copy of this PC's last session, made at this Host or Join because that
     * session's game ended without its session's end (a crash, a closed window), or null: its log beside it, and the copy,
     * go to the host with this session's reports (session N3, 2026-11-29).
     */
    public SessionLog(PlayLog text, Recorder recorder, Path lastSession, boolean shareReports) {
        this.text = text;
        this.recorder = recorder;
        this.lastSession = lastSession;
        this.shareReports = shareReports;
    }

    /** The recorder's copy of the last session, which ended without its session's end, or null. */
    public Path lastSession() {
        return lastSession;
    }

    public boolean shareReports() {
        return shareReports;
    }

    public PlayLog text() {
        return text;
    }

    /** The recorder, or null. */
    public Recorder recorder() {
        return recorder;
    }

    /** Logs new notices and the line count across game reloads. Player messages stay private. */
    public void logChat(Chat chat, Consumer<String> line) {
        int added = chat.added();
        int newLines = added - chatLines;
        if (newLines == 0)
            return;
        line.accept("chat: " + newLines + " new lines");
        for (int i = Math.max(0, chat.size() - newLines); i < chat.size(); i++) {
            Chat.Line entry = chat.line(i);
            if (entry.playerId() == Chat.NOTICE)
                line.accept("notification: " + entry.text());
        }
        chatLines = added;
    }

    /** Both close: nothing more is written. */
    public void close() {
        text.close();
        if (recorder != null)
            recorder.close();
    }
}
