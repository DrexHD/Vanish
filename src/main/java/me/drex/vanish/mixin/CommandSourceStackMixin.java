package me.drex.vanish.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.drex.vanish.api.VanishAPI;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CommandSourceStack.class)
public abstract class CommandSourceStackMixin {

    @Shadow
    @Final
    private @Nullable Entity entity;

    @WrapOperation(
        method = "broadcastToAdmins",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;sendSystemMessage(Lnet/minecraft/network/chat/Component;)V"
        )
    )
    //? if >= 26.4 {
    private static void hideCommandFeedback(ServerPlayer observer, Component component, Operation<Void> original, @Local(argsOnly = true) MinecraftServer server, @Local(argsOnly = true) CommandSource source) {
        ServerPlayer actor = null;
        // bit hacky to iterate all players here, to find the player source
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.commandSource() == source) {
                actor = player;
                break;
            }
        }
        if (actor != null && VanishAPI.isVanished(actor)) {
            VanishAPI.sendHiddenMessage(actor, observer, component);
        } else {
            original.call(observer, component);
        }
    }
    //? } else {
    /*public void hideCommandFeedback(ServerPlayer observer, Component component, Operation<Void> original) {
        if (this.entity instanceof ServerPlayer actor && VanishAPI.isVanished(actor)) {
            VanishAPI.sendHiddenMessage(actor, observer, component);
        } else {
            original.call(observer, component);
        }
    }*/
    //? }


}
