package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class TpaCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("tpa", "iridium.command.tpa.description", 0);
        CommandRegistry.registerCommandInfo("tpaccept", "iridium.command.tpaccept.description", 0);
        CommandRegistry.registerCommandInfo("tpdeny", "iridium.command.tpdeny.description", 0);

        dispatcher.register(Commands.literal("tpa")
            .requires(source -> source.hasPermission(0))
            .then(Commands.argument("target", EntityArgument.player()).executes(TpaCommands::teleportRequest))
        );

        dispatcher.register(Commands.literal("tpaccept")
            .requires(source -> source.hasPermission(0))
            .executes(TpaCommands::teleportAccept)
        );

        dispatcher.register(Commands.literal("tpdeny")
            .requires(source -> source.hasPermission(0))
            .executes(TpaCommands::teleportDeny)
        );
    }

    private static int teleportRequest(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer requester = context.getSource().getPlayerOrException();
            ServerPlayer target = EntityArgument.getPlayer(context, "target");

            if (requester == target) {
                requester.sendSystemMessage(Localization.getComponent("iridium.command.tpa.self_request", ChatFormatting.RED));
                return 0;
            }

            target.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                data.setTeleportRequester(requester.getUUID());
                data.setTeleportRequestTime(System.currentTimeMillis());
                requester.sendSystemMessage(Localization.getComponent("iridium.command.tpa.request_sent", ChatFormatting.GREEN, target.getName().getString()));
                target.sendSystemMessage(Localization.getComponent("iridium.command.tpa.request_received", ChatFormatting.YELLOW, requester.getName().getString(), Config.TPA_REQUEST_TIMEOUT.get()));
            });
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
        }
        return 1;
    }

    private static int teleportAccept(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer accepter = context.getSource().getPlayerOrException();
                accepter.getCapability(TeleportCapability.INSTANCE).ifPresent(accepterData -> {
                    UUID requesterUUID = accepterData.getTeleportRequester();
                    if (requesterUUID == null) {
                        accepter.sendSystemMessage(Localization.getComponent("iridium.command.tpa.no_pending_request", ChatFormatting.RED));
                        return;
                    }

                    int timeout = Config.TPA_REQUEST_TIMEOUT.get();
                    if (timeout > 0) {
                        long timeSinceRequest = (System.currentTimeMillis() - accepterData.getTeleportRequestTime()) / 1000;
                        if (timeSinceRequest > timeout) {
                            accepterData.setTeleportRequester(null);
                            accepter.sendSystemMessage(Localization.getComponent("iridium.command.tpa.request_expired", ChatFormatting.RED));
                            ServerPlayer requester = context.getSource().getServer().getPlayerList().getPlayer(requesterUUID);
                            if (requester != null) {
                                requester.sendSystemMessage(Localization.getComponent("iridium.command.tpa.requester_request_expired", ChatFormatting.RED, accepter.getName().getString()));
                            }
                            return;
                        }
                    }

                    ServerPlayer requester = context.getSource().getServer().getPlayerList().getPlayer(requesterUUID);
                    if (requester == null) {
                        accepter.sendSystemMessage(Localization.getComponent("iridium.command.tpa.requester_offline", ChatFormatting.RED));
                        accepterData.setTeleportRequester(null);
                        return;
                    }

                    requester.getCapability(TeleportCapability.INSTANCE).ifPresent(requesterData -> {
                        if (!CommandRegistry.canBypassChecks(requester)) {
                            long timeSinceLast = (System.currentTimeMillis() - requesterData.getLastTpaTeleportTime()) / 1000;
                            int cooldown = Config.TPA_COOLDOWN.get();
                            if (cooldown > 0 && timeSinceLast < cooldown) {
                                requester.sendSystemMessage(Localization.getComponent("iridium.command.tpa.requester_cooldown", ChatFormatting.YELLOW));
                                accepter.sendSystemMessage(Localization.getComponent("iridium.command.tpa.requester_cooldown_target", ChatFormatting.YELLOW, requester.getName().getString()));
                                return;
                            }

                            int cost = Config.TPA_XP_COST.get();
                            if (cost > 0 && requester.experienceLevel < cost) {
                                requester.sendSystemMessage(Localization.getComponent("iridium.command.tpa.requester_xp_insufficient", ChatFormatting.YELLOW));
                                accepter.sendSystemMessage(Localization.getComponent("iridium.command.tpa.requester_xp_insufficient_target", ChatFormatting.YELLOW, requester.getName().getString()));
                                return;
                            }
                        }

                        if (!CommandRegistry.canBypassChecks(requester)) {
                            requester.giveExperienceLevels(-Config.TPA_XP_COST.get());
                            requesterData.setLastTpaTeleportTime(System.currentTimeMillis());
                        }
                        accepterData.setTeleportRequester(null);
                        CommandRegistry.recordLastLocation(requester);

                        context.getSource().getServer().execute(() -> {
                            requester.teleportTo(accepter.serverLevel(), accepter.getX(), accepter.getY(), accepter.getZ(), accepter.getYRot(), accepter.getXRot());
                            requester.sendSystemMessage(Localization.getComponent("iridium.command.tpa.accepted_requester", ChatFormatting.GREEN, accepter.getName().getString()));
                            accepter.sendSystemMessage(Localization.getComponent("iridium.command.tpa.accepted_accepter", ChatFormatting.GREEN, requester.getName().getString()));
                        });
                    });
                });
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportDeny(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer denier = context.getSource().getPlayerOrException();
            denier.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                UUID requesterUUID = data.getTeleportRequester();
                if (requesterUUID == null) {
                    denier.sendSystemMessage(Localization.getComponent("iridium.command.tpa.no_pending_request", ChatFormatting.RED));
                    return;
                }

                data.setTeleportRequester(null);

                ServerPlayer requester = context.getSource().getServer().getPlayerList().getPlayer(requesterUUID);
                if (requester != null) {
                    requester.sendSystemMessage(Localization.getComponent("iridium.command.tpa.denied_requester", ChatFormatting.RED, denier.getName().getString()));
                }
                denier.sendSystemMessage(Localization.getComponent("iridium.command.tpa.denied_denier", ChatFormatting.RED));
            });
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
        }
        return 1;
    }
}
