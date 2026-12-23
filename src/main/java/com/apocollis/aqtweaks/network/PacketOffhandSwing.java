package com.apocollis.aqtweaks.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: this entity swings its offhand arm (plan 20261222-1700). Sent to the players tracking it. */
public class PacketOffhandSwing implements IMessage {
    public int entityId;

    public PacketOffhandSwing() {}

    public PacketOffhandSwing(int entityId) {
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

    public static class Handler implements IMessageHandler<PacketOffhandSwing, IMessage> {
        @Override
        public IMessage onMessage(PacketOffhandSwing message, MessageContext ctx) {
            if (!ctx.side.isClient()) return null;
            final int id = message.entityId;
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            mc.addScheduledTask(() -> {
                if (mc.world == null) return;
                com.apocollis.aqtweaks.dualwield.client.OffhandSwingState.start(mc.world.getEntityByID(id));
            });
            return null;
        }
    }
}
