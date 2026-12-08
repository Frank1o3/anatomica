package com.frank1o3.anatomica.command;

import com.frank1o3.anatomica.physics.PlayerHitboxScaleAccess;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Player;

/** Server commands for adjusting the vanilla player bounding box. */
public final class AnatomicaCommands {
    private AnatomicaCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var hitbox = Commands.literal("hitbox")
                    .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR));

            hitbox.then(Commands.literal("set")
                    .then(Commands.argument("player", EntityArgument.player())
                            .then(Commands.argument("width", FloatArgumentType.floatArg(0.25f, 4.0f))
                                    .then(Commands.argument("height", FloatArgumentType.floatArg(0.25f, 4.0f))
                                            .executes(context -> {
                                                Player player = EntityArgument.getPlayer(context, "player");
                                                float width = FloatArgumentType.getFloat(context, "width");
                                                float height = FloatArgumentType.getFloat(context, "height");
                                                setHitboxScale(player, width, height);
                                                context.getSource().sendSuccess(() -> Component.translatable(
                                                        "command.anatomica.hitbox.set.success",
                                                        player.getName(), width, height), true);
                                                return 1;
                                            })))));

            hitbox.then(Commands.literal("reset")
                    .then(Commands.argument("player", EntityArgument.player())
                            .executes(context -> {
                                Player player = EntityArgument.getPlayer(context, "player");
                                setHitboxScale(player, 1.0f, 1.0f);
                                context.getSource().sendSuccess(() -> Component.translatable(
                                        "command.anatomica.hitbox.reset.success", player.getName()), true);
                                return 1;
                            })));

            hitbox.then(Commands.literal("get")
                    .then(Commands.argument("player", EntityArgument.player())
                            .executes(context -> {
                                Player player = EntityArgument.getPlayer(context, "player");
                                PlayerHitboxScaleAccess scale = (PlayerHitboxScaleAccess) player;
                                context.getSource().sendSuccess(() -> Component.translatable(
                                        "command.anatomica.hitbox.get.success", player.getName(),
                                        scale.anatomica$getHitboxWidthScale(),
                                        scale.anatomica$getHitboxHeightScale()), false);
                                return 1;
                            })));

            dispatcher.register(Commands.literal("anatomica").then(hitbox));
        });
    }

    private static void setHitboxScale(Player player, float width, float height) {
        ((PlayerHitboxScaleAccess) player).anatomica$setHitboxScale(width, height);
        player.refreshDimensions();
    }
}
