package io.github.realyusufismail.yusufcore.light;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

@ApiStatus.Internal
public final class LevelLightSpace implements LightSpace {
    private final BlockGetter level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public LevelLightSpace(BlockGetter level) {
        this.level = level;
    }

    @Override
    public int block(int x, int y, int z) {
        BlockGetter chunk = loadedChunk(x, z);
        if (chunk == null) {
            return CLOSED;
        }
        BlockState state = chunk.getBlockState(pos.set(x, y, z));
        int opacity = state.getLightBlock(chunk, pos);
        if (opacity >= chunk.getMaxLightLevel()) {
            return CLOSED;
        }
        // vanilla takes max(1, opacity) for each step, so an opacity of 1 costs no more than air
        int cost = Math.max(0, opacity - 1);
        return state.canOcclude() && state.useShapeForLightOcclusion() ? cost | SHAPED : cost;
    }

    @Override
    public boolean facesBlock(int x, int y, int z, int dx, int dy, int dz) {
        Direction direction = Direction.fromDelta(dx, dy, dz);
        VoxelShape from = face(x, y, z, direction);
        VoxelShape to = face(x + dx, y + dy, z + dz, direction.getOpposite());
        return Shapes.faceShapeOccludes(from, to);
    }

    private VoxelShape face(int x, int y, int z, Direction direction) {
        BlockGetter chunk = loadedChunk(x, z);
        if (chunk == null) {
            return Shapes.block();
        }
        BlockState state = chunk.getBlockState(pos.set(x, y, z));
        return LightEngine.getOcclusionShape(chunk, pos, state, direction);
    }

    // Level.getBlockState would load the chunk
    private BlockGetter loadedChunk(int x, int z) {
        return level instanceof Level world ? world.getChunkSource().getChunkNow(x >> 4, z >> 4) : level;
    }
}
