package com.hbm.packet.toclient;

import com.hbm.render.entity.RestraintClient;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

/** Server-owned progress for one physical use press. A negative percentage cancels it. */
public final class RestraintProgressPacket implements IMessage {
    private int press, target, percent;

    public RestraintProgressPacket() { }

    public RestraintProgressPacket(int press, int target, int percent) {
        this.press = press;
        this.target = target;
        this.percent = percent;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(press);
        buffer.writeInt(target);
        buffer.writeByte(percent);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        press = buffer.readInt();
        target = buffer.readInt();
        percent = buffer.readByte();
    }

    public static final class Handler implements IMessageHandler<RestraintProgressPacket, IMessage> {
        @Override @SideOnly(Side.CLIENT)
        public IMessage onMessage(RestraintProgressPacket packet, MessageContext context) {
            Minecraft client = Minecraft.getMinecraft();
            World world = client.theWorld;
            client.func_152344_a(() -> {
                if(world != null && world == client.theWorld && client.getNetHandler() == context.getClientHandler())
                    RestraintClient.showProgress(client, packet.press, packet.target, packet.percent);
            });
            return null;
        }
    }
}
