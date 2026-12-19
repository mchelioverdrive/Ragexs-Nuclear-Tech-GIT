package com.hbm.packet.toclient;

import com.hbm.world.season.Season;
import com.hbm.world.season.SeasonClient;
import com.hbm.world.season.SeasonClimate;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class SeasonStatePacket implements IMessage {
    private int dimension;
    private SeasonClimate climate;

    public SeasonStatePacket() { }

    public SeasonStatePacket(int dimension, SeasonClimate climate) {
        this.dimension = dimension;
        this.climate = climate;
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension).writeByte(climate == null ? -1 : climate.season.ordinal());
        if(climate == null) return;
        buffer.writeFloat(climate.dimensionStrength).writeInt(climate.biomeStrengths.size());
        climate.biomeStrengths.forEach((id, strength) -> buffer.writeInt(id).writeFloat(strength));
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        Season season = Season.byId(buffer.readByte());
        climate = null;
        if(season == null) return;
        float dimensionStrength = buffer.readFloat();
        int count = buffer.readInt();
        if(count < 0 || count != buffer.readableBytes() / 8) throw new IllegalArgumentException("Invalid biome strength count");
        Map<Integer, Float> strengths = new HashMap<>();
        for(int i = 0; i < count; i++) {
            int id = buffer.readInt();
            strengths.put(id, buffer.readFloat());
        }
        climate = new SeasonClimate(season, dimensionStrength, Collections.unmodifiableMap(strengths));
    }

    public static final class Handler implements IMessageHandler<SeasonStatePacket, IMessage> {
        @Override @SideOnly(Side.CLIENT)
        public IMessage onMessage(SeasonStatePacket packet, MessageContext context) {
            SeasonClient.receive(context, packet.dimension, packet.climate);
            return null;
        }
    }
}
