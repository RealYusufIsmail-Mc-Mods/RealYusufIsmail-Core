package io.github.realyusufismail.yusufcore.light;

import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public interface LightSpace {
    int CLOSED = -1;
    int COST = 0xFF;
    int SHAPED = 0x100;

    // CLOSED, or the extra cost of passing through, plus SHAPED if one of the faces can block
    int block(int x, int y, int z);

    boolean facesBlock(int x, int y, int z, int dx, int dy, int dz);
}
