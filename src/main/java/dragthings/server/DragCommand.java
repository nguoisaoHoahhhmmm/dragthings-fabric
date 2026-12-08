package dragthings.server;

import dragthings.config.GameplayConfig;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * /dragthings reload  (operators): reads physics.json, weight.json,
 * mob_drag.json and rituals.json again, so a server can be tuned without a
 * restart. Players' own client files are not touched; they reload on restart.
 */
public final class DragCommand {

    private DragCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("dragthings")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("reload").executes(context -> {
                            GameplayConfig.load();
                            context.getSource().sendSuccess(() -> Component.literal(
                                    "Drag Things config reloaded (physics, weight, mob_drag, rituals)."), true);
                            return 1;
                        }))));
    }
}
