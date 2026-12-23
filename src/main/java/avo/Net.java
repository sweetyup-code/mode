package avo;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

public class Net {
    static SimpleNetworkWrapper CH;

    static void init() {
        CH = NetworkRegistry.INSTANCE.newSimpleChannel("avo");
        CH.registerMessage(Handler.class, Msg.class, 0, Side.CLIENT);
    }

    static void send(EntityPlayer p, String s) {
        if (p instanceof EntityPlayerMP) CH.sendTo(new Msg(s), (EntityPlayerMP) p);
    }

    public static class Msg implements IMessage {
        String s = "";
        public Msg() {}
        Msg(String s) { this.s = s; }
        @Override public void fromBytes(ByteBuf b) { s = ByteBufUtils.readUTF8String(b); }
        @Override public void toBytes(ByteBuf b) { ByteBufUtils.writeUTF8String(b, s); }
    }

    public static class Handler implements IMessageHandler<Msg, IMessage> {
        @Override
        public IMessage onMessage(Msg m, MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(() -> Client_.receive(m.s));
            return null;
        }
    }
}
