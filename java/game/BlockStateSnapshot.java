// SPDX-License-Identifier: GPL-3.0-or-later
package exoforge.registry;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Runtime adapter candidate for Mojang-mapped Forge 1.20.1 / NeoForge 1.21.1.
 * Must be compiled and tested with each target separately. Call on server thread.
 */
public final class BlockStateSnapshot {
    private static <T extends Comparable<T>> String describe(BlockState state, Property<T> p) {
        return p.getName() + "=" + p.getName(state.getValue(p));
    }
    public static int dump(Path target) throws IOException {
        var rows = new ArrayList<SnapshotCodec.Row>();
        for (Block block : BuiltInRegistries.BLOCK) {
            String key = BuiltInRegistries.BLOCK.getKey(block).toString();
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                String props = state.getProperties().stream()
                    .sorted(Comparator.comparing(Property::getName))
                    .map(p -> describe(state, p)).collect(Collectors.joining(","));
                rows.add(new SnapshotCodec.Row(Block.getId(state),
                    key + (props.isEmpty() ? "" : "[" + props + "]")));
            }
        }
        rows.sort(Comparator.comparingInt(SnapshotCodec.Row::id));
        SnapshotCodec.writeAtomic(target, SnapshotCodec.encode(rows));
        return rows.size();
    }
}
