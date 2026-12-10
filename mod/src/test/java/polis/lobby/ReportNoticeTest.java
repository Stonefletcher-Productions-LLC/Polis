package polis.lobby;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReportNoticeTest {

    @TempDir
    Path dir;

    @Test
    void checkboxAloneDoesNotDismissOrAllowSharing() {
        ReportNotice notice = new ReportNotice(LobbyPrefs.defaults());
        assertTrue(notice.pending());
        assertFalse(notice.sharing());
        notice.toggleDontAskAgain();
        assertTrue(notice.dontAskAgain());
        assertTrue(notice.pending());
        assertFalse(notice.sharing());

        notice.answer(true);
        assertFalse(notice.pending());
        assertTrue(notice.sharing());
        notice.answer(false);
        assertTrue(notice.sharing());
    }

    @Test
    void asksAgainWithAnUntickedBoxEvenAfterSharing() throws IOException {
        Path file = dir.resolve("lobby.properties");
        LobbyPrefs prefs = LobbyPrefs.defaults();
        ReportNotice notice = new ReportNotice(prefs);
        notice.toggleDontAskAgain();
        notice.toggleDontAskAgain();
        notice.answer(true);
        prefs.save(file);

        ReportNotice next = new ReportNotice(LobbyPrefs.load(file));
        assertTrue(next.pending());
        assertFalse(next.dontAskAgain());
        assertFalse(next.sharing());
    }

    @Test
    void remembersEitherAnswerWhenAskedNotToShowAgain() throws IOException {
        Path file = dir.resolve("lobby.properties");
        for (boolean share : new boolean[] { false, true }) {
            LobbyPrefs prefs = LobbyPrefs.defaults();
            ReportNotice notice = new ReportNotice(prefs);
            notice.toggleDontAskAgain();
            notice.answer(share);
            assertFalse(notice.pending());
            assertTrue(notice.sharing() == share);
            prefs.save(file);

            ReportNotice next = new ReportNotice(LobbyPrefs.load(file));
            assertFalse(next.pending());
            assertTrue(next.sharing() == share);
        }
    }

    @Test
    void olderSettingsAskBeforeSharingEvenIfReportsWereOn() throws IOException {
        Path file = dir.resolve("lobby.properties");
        Files.writeString(file, "format=1\nreports=true\n");
        ReportNotice notice = new ReportNotice(LobbyPrefs.load(file));
        assertTrue(notice.pending());
        assertFalse(notice.sharing());
        notice.answer(false);
        assertFalse(notice.pending());
        assertFalse(notice.sharing());
    }
}
