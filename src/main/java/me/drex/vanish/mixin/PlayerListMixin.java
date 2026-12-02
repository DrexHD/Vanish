package me.drex.vanish.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import eu.pb4.playerdata.api.PlayerDataApi;
import me.drex.vanish.api.VanishAPI;
import me.drex.vanish.api.VanishEvents;
import me.drex.vanish.config.ConfigManager;
import me.drex.vanish.util.Arguments;
import me.drex.vanish.util.VanishBossBar;
import me.drex.vanish.util.VanishData;
import me.drex.vanish.util.VanishManager;
import me.drex.vanish.util.VanishedEntity;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
//? if > 1.21.10 {
import net.minecraft.server.permissions.PermissionSet;
//? }
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

import static me.drex.vanish.util.VanishManager.VANISH_DATA_STORAGE;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    // Inject as early as possible, but after LuckPerms initialized its user data
    @Inject(
        method = "placeNewPlayer",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;sendPlayerPermissionLevel(Lnet/minecraft/server/level/ServerPlayer;)V"
        )
    )
    private void vanishOnJoin(Connection connection, ServerPlayer actor, CommonListenerCookie commonListenerCookie, CallbackInfo ci) {
        TriState result = VanishEvents.JOIN_EVENT.invoker().onJoin(actor);
        if (result != TriState.DEFAULT) {
            VanishData data = PlayerDataApi.getCustomDataFor(actor.level().getServer(), actor.getUUID(), VANISH_DATA_STORAGE);
            if (data == null) data = new VanishData();
            data.vanished = result.get();
            PlayerDataApi.setCustomDataFor(actor.level().getServer(), actor.getUUID(), VANISH_DATA_STORAGE, data);
            ((VanishedEntity) actor).vanish$setDirty();
        }
        if (VanishManager.isVanished(actor) && ConfigManager.vanish().bossBar) {
            connection.send(ClientboundBossEventPacket.createAddPacket(VanishBossBar.INSTANCE));
        }
    }

    @WrapOperation(
        method = "placeNewPlayer",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"
        )
    )
    public void hideJoinMessage(PlayerList playerList, Component component, boolean bl, Operation<Void> original, Connection connection, ServerPlayer actor) {
        if (VanishAPI.isVanished(actor)) {
            if (ConfigManager.vanish().sendJoinDisconnectMessage) {
                VanishAPI.broadcastHiddenMessage(actor, component);
            }
        } else {
            original.call(playerList, component, bl);
        }
    }

    @WrapWithCondition(
        method = "broadcast",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"
        )
    )
    public boolean hideGameEvents(ServerGamePacketListenerImpl packetListener, Packet<?> packet, Player player) {
        Entity entity;
        if (player instanceof ServerPlayer serverPlayer) {
            entity = serverPlayer;
        } else {
            entity = Arguments.ACTIVE_ENTITY.get();
        }
        if (entity instanceof TraceableEntity traceableEntity && traceableEntity.getOwner() instanceof ServerPlayer owner) {
            entity = owner;
        }
        if (entity instanceof ServerPlayer actor) {
            return VanishAPI.canSeePlayer(actor, packetListener.player);
        } else {
            return true;
        }
    }

    @Redirect(
        method = "canPlayerLogin",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/server/players/PlayerList;players:Ljava/util/List;"
        )
    )
    private List<ServerPlayer> getNonVanishedPlayerCount(PlayerList playerList) {
        return VanishAPI.getVisiblePlayers(playerList.getServer().createCommandSourceStack().withPermission(/*? if > 1.21.10 {*/ PermissionSet.NO_PERMISSIONS /*?} else {*//*0*//*?}*/));
    }

}
