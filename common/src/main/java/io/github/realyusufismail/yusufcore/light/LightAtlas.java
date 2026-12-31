package io.github.realyusufismail.yusufcore.light;

import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.function.Consumer;

// where each light's field sits in the 3D texture: x along u, z along v and y along w
@ApiStatus.Internal
public final class LightAtlas {
    public static final int ACROSS = 4;
    public static final int SLOT = 2 * LightEngine.MAX_RADIUS + 2;
    public static final int WIDTH = ACROSS * SLOT;
    public static final int HEIGHT = ACROSS * SLOT;
    public static final int DEPTH = SLOT;

    private final Object[] keys = new Object[MovingLights.MAX_LIGHTS];
    private final LightEngine.Field[] uploaded = new LightEngine.Field[MovingLights.MAX_LIGHTS];

    // the slot of each view, or -1 when there is no room
    public int[] place(List<LightEngine.View> views, Consumer<Upload> upload) {
        for (int slot = 0; slot < keys.length; slot++) {
            Object key = keys[slot];
            if (views.stream().noneMatch(view -> view.key() == key)) {
                keys[slot] = null;
                uploaded[slot] = null;
            }
        }
        int[] slots = new int[views.size()];
        for (int i = 0; i < slots.length; i++) {
            LightEngine.View view = views.get(i);
            int slot = slotOf(view.key());
            if (slot < 0) {
                slot = slotOf(null);
            }
            slots[i] = slot;
            if (slot >= 0) {
                keys[slot] = view.key();
                if (uploaded[slot] != view.field()) {
                    uploaded[slot] = view.field();
                    upload.accept(new Upload(u(slot), v(slot), view.field().side(), texels(view.field())));
                }
            }
        }
        return slots;
    }

    public void clear() {
        for (int slot = 0; slot < keys.length; slot++) {
            keys[slot] = null;
            uploaded[slot] = null;
        }
    }

    public static int u(int slot) {
        return slot % ACROSS * SLOT;
    }

    public static int v(int slot) {
        return slot / ACROSS * SLOT;
    }

    private int slotOf(Object key) {
        for (int slot = 0; slot < keys.length; slot++) {
            if (keys[slot] == key) {
                return slot;
            }
        }
        return -1;
    }

    // two bytes a cell: the light, and 255 where light can be
    private static byte[] texels(LightEngine.Field field) {
        byte[] levels = field.levels();
        byte[] texels = new byte[2 * levels.length];
        for (int i = 0; i < levels.length; i++) {
            texels[2 * i] = levels[i];
            texels[2 * i + 1] = field.closed()[i] ? 0 : (byte) 255;
        }
        return texels;
    }

    public record Upload(int u, int v, int side, byte[] texels) {
    }
}
