package sosdet.rig;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import settlement.main.SETT;
import settlement.room.main.Room;

/**
 * The rig's room state dump (engine ADR 0006): every room the rooms map saves (RoomsMap.saver writes each with Java
 * serialization), field by field, as one line per value: {@code room <index> <class> <path>=<value>}. Two copies'
 * dumps diff to the room and the field that differs, where the "rooms map" part's bytes can't name it. Test tooling,
 * not for the step's hot path: it allocates freely.
 */
final class RoomStateDump {

    private static final int MAX_DEPTH = 6;
    private static final int MAX_ELEMENTS = 4096;

    private final StringBuilder out = new StringBuilder();
    private final Map<Object, String> seen = new IdentityHashMap<>();

    private RoomStateDump() {
    }

    static String dump() {
        Room[] rooms;
        try {
            Field f = SETT.ROOMS().map.getClass().getDeclaredField("rooms");
            f.setAccessible(true);
            rooms = (Room[]) f.get(SETT.ROOMS().map);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("SOSDET rig: no RoomsMap.rooms", e);
        }
        RoomStateDump d = new RoomStateDump();
        for (int i = 0; i < rooms.length; i++) {
            Room r = rooms[i];
            if (r == null || isSingleton(r)) {
                continue;
            }
            String prefix = "room " + i + " " + r.getClass().getName() + " ";
            d.seen.clear();
            d.seen.put(r, "this");
            d.fields(prefix, r, 0);
        }
        return d.out.toString();
    }

    private static boolean isSingleton(Room r) {
        try {
            Field f = Room.class.getDeclaredField("singleton");
            f.setAccessible(true);
            return f.getBoolean(r);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("SOSDET rig: no Room.singleton", e);
        }
    }

    /** What Java serialization writes of {@code o}: every non-static, non-transient field, superclasses first. */
    private void fields(String path, Object o, int depth) {
        List<Class<?>> chain = new ArrayList<>();
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            chain.add(0, c);
        }
        for (Class<?> c : chain) {
            for (Field f : c.getDeclaredFields()) {
                int m = f.getModifiers();
                if (Modifier.isStatic(m) || Modifier.isTransient(m)) {
                    continue;
                }
                Object v;
                try {
                    f.setAccessible(true);
                    v = f.get(o);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    out.append(path).append(c.getSimpleName()).append('.').append(f.getName()).append("=?\n");
                    continue;
                }
                value(path + c.getSimpleName() + "." + f.getName(), v, depth);
            }
        }
    }

    private void value(String path, Object v, int depth) {
        if (v == null || v instanceof Number || v instanceof Boolean || v instanceof Character || v instanceof CharSequence
                || v instanceof Enum<?> || v instanceof Class<?>) {
            out.append(path).append('=').append(v instanceof Class<?> ? ((Class<?>) v).getName() : String.valueOf(v))
                    .append('\n');
            return;
        }
        if (v instanceof Room && seen.containsKey(v) == false && depth > 0) {
            out.append(path).append("=room ").append(((Room) v).index()).append('\n');
            return;
        }
        String was = seen.get(v);
        if (was != null) {
            out.append(path).append("=ref ").append(was).append('\n');
            return;
        }
        seen.put(v, path);
        if (v.getClass().isArray()) {
            int n = Array.getLength(v);
            out.append(path).append(".length=").append(n).append('\n');
            for (int i = 0; i < Math.min(n, MAX_ELEMENTS); i++) {
                value(path + "[" + i + "]", Array.get(v, i), depth + 1);
            }
            return;
        }
        if (depth >= MAX_DEPTH) {
            out.append(path).append("=(").append(v.getClass().getName()).append(")\n");
            return;
        }
        fields(path + ".", v, depth + 1);
    }
}
