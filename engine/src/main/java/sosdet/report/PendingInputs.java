package sosdet.report;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** The city's unapplied transfers, saved in world application order. */
public final class PendingInputs {

    private static final int VERSION = 1;
    private static final int INPUT_HEADER_BYTES = 3 * Integer.BYTES;

    private PendingInputs() {
    }

    public static byte[] save(Reports reports, List<Input> unstamped) {
        List<Input> pending = new ArrayList<>();
        if (reports != null) {
            reports.copyPendingInputs(pending);
        }
        pending.addAll(unstamped);
        int size = 2 * Integer.BYTES;
        for (Input input : pending) {
            size += INPUT_HEADER_BYTES + input.length();
        }
        ByteBuffer bytes = ByteBuffer.allocate(size);
        bytes.putInt(VERSION).putInt(pending.size());
        for (Input input : pending) {
            bytes.putInt(input.kind.ordinal()).putInt(input.arg).putInt(input.length()).put(input.raw());
        }
        return bytes.array();
    }

    public static List<Input> load(byte[] payload) {
        ByteBuffer bytes = ByteBuffer.wrap(payload);
        if (bytes.remaining() < 2 * Integer.BYTES || bytes.getInt() != VERSION) {
            throw new IllegalArgumentException("SOSDET: invalid pending city inputs version or header");
        }
        int count = bytes.getInt();
        if (count < 0 || count > bytes.remaining() / INPUT_HEADER_BYTES) {
            throw new IllegalArgumentException("SOSDET: invalid pending city input count " + count);
        }
        InputKind[] kinds = InputKind.values();
        List<Input> inputs = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            if (bytes.remaining() < INPUT_HEADER_BYTES) {
                throw new IllegalArgumentException("SOSDET: truncated pending city input " + i);
            }
            int kind = bytes.getInt();
            int arg = bytes.getInt();
            int size = bytes.getInt();
            if (kind < 0 || kind >= kinds.length || size < 0 || size > bytes.remaining()) {
                throw new IllegalArgumentException("SOSDET: invalid pending city input " + i);
            }
            byte[] data = new byte[size];
            bytes.get(data);
            inputs.add(new Input(kinds[kind], arg, data));
        }
        if (bytes.hasRemaining()) {
            throw new IllegalArgumentException("SOSDET: trailing bytes after pending city inputs");
        }
        return inputs;
    }
}
