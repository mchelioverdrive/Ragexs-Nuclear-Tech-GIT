package com.hbm.packet.toclient;

import com.hbm.world.underworld.UnderworldTitleClient;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;

public final class UnderworldTitlePacket implements IMessage {
    private int dimension;
    private long entered;

    public UnderworldTitlePacket() { }

    public UnderworldTitlePacket(int dimension, long entered) {
        this.dimension = dimension;
        this.entered = entered;
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        entered = buffer.readLong();
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension).writeLong(entered);
    }

    public static final class Handler implements IMessageHandler<UnderworldTitlePacket, IMessage> {
        @Override @SideOnly(Side.CLIENT)
        public IMessage onMessage(UnderworldTitlePacket packet, MessageContext context) {
            Minecraft client = Minecraft.getMinecraft();
            NetHandlerPlayClient connection = context.getClientHandler();
            client.func_152344_a(new Runnable() {
                @Override public void run() {
                    if(client.getNetHandler() == connection)
                        UnderworldTitleClient.accept(client.theWorld, packet.dimension, packet.entered);
                }
            });
            return null;
        }
    }
}
