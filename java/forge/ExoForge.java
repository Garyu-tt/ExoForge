// SPDX-License-Identifier: GPL-3.0-or-later
package exoforge.forge;

import exoforge.registry.BlockStateSnapshot;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import java.io.IOException;

@Mod("exoforge")
public final class ExoForge {
    public ExoForge() {
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
    }
    private void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("exoforge_dump_registry")
          .requires(source -> source.hasPermission(2))
          .executes(context -> {
              var source = context.getSource();
              try {
                  var path = source.getServer().getWorldPath(LevelResource.ROOT).resolve("exoforge-registry.rbr");
                  int count = BlockStateSnapshot.dump(path);
                  source.sendSuccess(() -> Component.literal("ExoForge: exported " + count + " block states"), false);
                  return count;
              } catch (IOException failure) {
                  source.sendFailure(Component.literal("ExoForge: registry export failed"));
                  return 0;
              }
          }));
    }
}
