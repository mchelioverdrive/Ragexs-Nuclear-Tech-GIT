package com.hbm.compat.xenofactions;

import api.hbm.world.PetroleumSurvey;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;

public final class ResourceMapPacket implements IMessage {
    int token, dimension, x, z;

    public ResourceMapPacket() { }

    ResourceMapPacket(int token, int dimension, int x, int z) {
        this.token = token;
        this.dimension = dimension;
        this.x = x;
        this.z = z;
    }

    @Override public void fromBytes(ByteBuf buf) {
        token = buf.readInt();
        dimension = buf.readInt();
        x = buf.readInt();
        z = buf.readInt();
    }

    @Override public void toBytes(ByteBuf buf) {
        buf.writeInt(token).writeInt(dimension).writeInt(x).writeInt(z);
    }

    public static final class Handler implements IMessageHandler<ResourceMapPacket, IMessage> {
        @Override public IMessage onMessage(ResourceMapPacket packet, MessageContext context) {
            ResourceMapServer.request(context.getServerHandler().playerEntity, packet);
            return null;
        }
    }

    public static final class Result implements IMessage {
        int token;
        PetroleumSurvey.Estimate estimate;

        public Result() { }

        Result(int token, PetroleumSurvey.Estimate estimate) {
            this.token = token;
            this.estimate = estimate;
        }

        @Override public void fromBytes(ByteBuf buf) {
            token = buf.readInt();
            if (buf.readBoolean()) {
                estimate = new PetroleumSurvey.Estimate(buf.readInt(), buf.readInt(), buf.readInt(),
                    buf.readInt(), buf.readInt(), buf.readBoolean());
            }
        }

        @Override public void toBytes(ByteBuf buf) {
            buf.writeInt(token).writeBoolean(estimate != null);
            if (estimate != null) buf.writeInt(estimate.biome).writeInt(estimate.oil).writeInt(estimate.oilSand)
                .writeInt(estimate.gas).writeInt(estimate.bedrockColumns).writeBoolean(estimate.historical);
        }
    }

    public static final class ResultHandler implements IMessageHandler<Result, IMessage> {
        @Override @SideOnly(Side.CLIENT)
        public IMessage onMessage(Result packet, MessageContext context) {
            Minecraft mc = Minecraft.getMinecraft();
            NetHandlerPlayClient connection = context.getClientHandler();
            mc.func_152344_a(() -> {
                if (mc.getNetHandler() == connection) ResourceMapClient.INSTANCE.receive(packet);
            });
            return null;
        }
    }
}
