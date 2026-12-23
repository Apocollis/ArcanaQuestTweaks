package com.apocollis.aqtweaks.network;

import com.apocollis.aqtweaks.dualwield.OffhandAttack;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client to server: attack this entity with the offhand weapon (plan 20261222-1700). */
public class PacketOffhandAttack implements IMessage {
    public int entityId;

    public PacketOffhandAttack() {}

    public PacketOffhandAttack(int entityId) {
        this.entityId = entityId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
    }

    public static class Handler implements IMessageHandler<PacketOffhandAttack, IMessage> {
        @Override
        public IMessage onMessage(PacketOffhandAttack message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            if (player == null) return null;
            MinecraftServer server = player.getServer();
            if (server == null) return null;
            final int id = message.entityId;
            server.addScheduledTask(() -> {
                Entity target = player.world.getEntityByID(id);
                OffhandAttack.perform(player, target);
            });
            return null;
        }
    }
}
