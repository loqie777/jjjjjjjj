package dev.krampus;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers every block the fight changes, so the arena can be put back. */
final class TempBlocks {
	private record Change(BlockPos pos, BlockState original, BlockState placed) {
		static final Codec<List<Change>> LIST = RecordCodecBuilder.<Change>create(i -> i.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Change::pos),
				BlockState.CODEC.fieldOf("original").forGetter(Change::original),
				BlockState.CODEC.fieldOf("placed").forGetter(Change::placed)
		).apply(i, Change::new)).listOf();
	}

	private final List<Change> changes = new ArrayList<>();

	/** Places only into air or plants. */
	boolean place(ServerLevel level, BlockPos pos, BlockState state) {
		if (!level.getBlockState(pos).canBeReplaced()) return false;
		return swap(level, pos, state);
	}

	/** Replaces a block, leaving chests and unbreakable blocks alone. */
	boolean swap(ServerLevel level, BlockPos pos, BlockState state) {
		BlockState old = level.getBlockState(pos);
		if (old.hasBlockEntity() || old.getDestroySpeed(level, pos) < 0) return false;
		changes.add(new Change(pos.immutable(), old, state));
		level.setBlockAndUpdate(pos, state);
		return true;
	}

	/** Restores blocks of one kind, or everything when kind is null. Newest first. */
	void restore(ServerLevel level, Block kind) {
		for (int i = changes.size() - 1; i >= 0; i--) {
			Change c = changes.get(i);
			if (kind != null && !c.placed().is(kind)) continue;
			BlockState now = level.getBlockState(c.pos());
			// Do not overwrite something a player built there meanwhile
			if (now.is(c.placed().getBlock()) || now.canBeReplaced()) {
				level.setBlockAndUpdate(c.pos(), c.original());
			}
			changes.remove(i);
		}
	}

	void save(ValueOutput output) {
		output.store("temp_blocks", Change.LIST, List.copyOf(changes));
	}

	void load(ValueInput input) {
		changes.clear();
		input.read("temp_blocks", Change.LIST).ifPresent(changes::addAll);
	}
}
