package com.apocollis.aqtweaks.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server to client: the player's Vein Rhythm stack count after a qualifying break (plan 20261224-1900 A2). The client
 * decides when a block finishes, so it needs the stacks to dig at the same speed as the server. The client starts the
 * window at the tick it receives the packet.
 */
public class PacketVeinRhythm implements IMessage {
    public int stacks;

    public PacketVeinRhythm() {}

    public PacketVeinRhythm(int stacks) {
        this.stacks = stacks;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        stacks = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(Math.max(0, Math.min(127, stacks)));
    }

    public static class Handler implements IMessageHandler<PacketVeinRhythm, IMessage> {
        @Override
        public IMessage onMessage(PacketVeinRhythm message, MessageContext ctx) {
            if (!ctx.side.isClient()) return null;
            final int stacks = message.stacks;
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            // Only an int crosses into the client class (see VeinRhythmPacketClient for why).
            mc.addScheduledTask(() -> com.apocollis.aqtweaks.reskillable.client.VeinRhythmPacketClient.receive(stacks));
            return null;
        }
    }
}
