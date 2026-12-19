package com.hbm.packet.toserver;

import com.hbm.handler.restraint.Restraints;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Reports the use key for a native entity interaction. It cannot authorize a target or advance progress. */
public final class RestraintInputPacket implements IMessage {
    private int press, target;
    private boolean held;

    public RestraintInputPacket() { }

    public RestraintInputPacket(int press, int target, boolean held) {
        this.press = press;
        this.target = target;
        this.held = held;
    }

    public int press() { return press; }
    public boolean holds(int entityId) { return held && target == entityId; }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(press);
        buffer.writeInt(target);
        buffer.writeBoolean(held);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        press = buffer.readInt();
        target = buffer.readInt();
        held = buffer.readBoolean();
    }

    public static final class Handler implements IMessageHandler<RestraintInputPacket, IMessage> {
        @Override public IMessage onMessage(RestraintInputPacket packet, MessageContext context) {
            if(packet.press != 0) Restraints.offerInput(context.getServerHandler().playerEntity, packet);
            return null;
        }
    }
}
