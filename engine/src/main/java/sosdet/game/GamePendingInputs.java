package sosdet.game;

import java.io.IOException;
import java.util.List;

import game.save.Savable;
import snake2d.util.file.FileGetter;
import snake2d.util.file.FilePutter;
import sosdet.Hooks;
import sosdet.report.Input;
import sosdet.report.PendingInputs;

/** Co-op saves keep inputs that the city recorded and the world has yet to apply. */
public final class GamePendingInputs extends Savable {

    private static final int VERSION = 1;
    private byte[] loaded = new byte[0];

    GamePendingInputs() {
        super("SOSDET_PENDING_CITY_INPUTS");
    }

    /** Moves the saved inputs into the session once, before its first city part. */
    public List<Input> take() {
        if (loaded.length == 0) {
            return List.of();
        }
        List<Input> inputs = PendingInputs.load(loaded);
        loaded = new byte[0];
        return inputs;
    }

    @Override
    protected void save(FilePutter file) {
        byte[] live = Hooks.pendingCityInputsForSave();
        byte[] payload = live == null ? loaded : live;
        file.i(VERSION);
        file.i(payload.length);
        file.bs(payload);
    }

    @Override
    protected void load(FileGetter file) throws IOException {
        int version = file.i();
        if (version != VERSION) {
            throw new IOException("SOSDET: pending city inputs version " + version);
        }
        int length = file.i();
        if (length < 0 || length > 4L * file.remainingInts()) {
            throw new IOException("SOSDET: pending city input payload of " + length + " bytes");
        }
        loaded = new byte[length];
        file.bs(loaded);
    }

    @Override
    protected void loadFail() {
        loaded = new byte[0];
    }
}
