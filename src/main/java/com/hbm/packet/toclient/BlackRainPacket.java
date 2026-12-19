package com.hbm.packet.toclient;

import java.util.ArrayList;
import java.util.List;

import com.hbm.explosion.nuclear.BlackRain.Area;
import com.hbm.render.entity.effect.RenderFallout;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;

public final class BlackRainPacket implements IMessage {
	private static final int AREA_BYTES = 24;
	private int dimension;
	private List<Area> areas;

	public BlackRainPacket() { }

	public BlackRainPacket(int dimension, long now, List<Area> areas) {
		this.dimension = dimension;
		this.areas = new ArrayList<>(areas.size());
		for(Area area : areas) this.areas.add(new Area(area.x, area.z, area.radius, area.end - now));
	}

	@Override
	public void fromBytes(ByteBuf buffer) {
		dimension = buffer.readInt();
		areas = new ArrayList<>(buffer.readableBytes() / AREA_BYTES);
		while(buffer.readableBytes() >= AREA_BYTES) {
			areas.add(new Area(buffer.readDouble(), buffer.readDouble(), buffer.readInt(), buffer.readInt()));
		}
	}

	@Override
	public void toBytes(ByteBuf buffer) {
		buffer.writeInt(dimension);
		for(Area area : areas) {
			buffer.writeDouble(area.x).writeDouble(area.z).writeInt(area.radius).writeInt((int)area.end);
		}
	}

	public static final class Handler implements IMessageHandler<BlackRainPacket, IMessage> {
		@Override
		@SideOnly(Side.CLIENT)
		public IMessage onMessage(BlackRainPacket packet, MessageContext context) {
			Minecraft client = Minecraft.getMinecraft();
			NetHandlerPlayClient connection = context.getClientHandler();
			client.func_152344_a(() -> {
				if(client.getNetHandler() == connection && client.theWorld != null
						&& client.theWorld.provider.dimensionId == packet.dimension) {
					RenderFallout.acceptBlackRain(client.theWorld, packet.areas);
				}
			});
			return null;
		}
	}
}
