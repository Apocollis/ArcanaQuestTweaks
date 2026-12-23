package com.apocollis.aqtweaks.network;

import com.apocollis.aqtweaks.dualwield.DualUseGate;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client to server: allow the next offhand throw or parry start (plan 20261222-1700). */
public class PacketOffhandUse implements IMessage {

    public PacketOffhandUse() {}

    @Override
    public void fromBytes(ByteBuf buf) {}

    @Override
    public void toBytes(ByteBuf buf) {}

    public static class Handler implements IMessageHandler<PacketOffhandUse, IMessage> {
        @Override
        public IMessage onMessage(PacketOffhandUse message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            if (player == null) return null;
            MinecraftServer server = player.getServer();
            if (server == null) return null;
            server.addScheduledTask(() -> DualUseGate.grant(player));
            return null;
        }
    }
}
