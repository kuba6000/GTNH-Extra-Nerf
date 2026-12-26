package pl.kuba6000.gtnhextranerf.nether;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import pl.kuba6000.gtnhextranerf.GTNHExtraNerf;

/** Sends a player's own heat to their client. */
final class NetherHeatSync {

    private static final HeatLevel[] LEVELS = HeatLevel.values();
    private static SimpleNetworkWrapper channel;

    private NetherHeatSync() {}

    static void initialize() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel("gtnhextra_heat");
        channel.registerMessage(Handler.class, Message.class, 0, Side.CLIENT);
    }

    static void send(EntityPlayerMP player, int heat, HeatLevel level) {
        channel.sendTo(new Message(heat, level), player);
    }

    public static final class Message implements IMessage {

        private int heat;
        private HeatLevel level;

        public Message() {}

        private Message(int heat, HeatLevel level) {
            this.heat = heat;
            this.level = level;
        }

        @Override
        public void fromBytes(ByteBuf buffer) {
            heat = buffer.readShort();
            level = LEVELS[buffer.readByte()];
        }

        @Override
        public void toBytes(ByteBuf buffer) {
            buffer.writeShort(heat);
            buffer.writeByte(level.ordinal());
        }
    }

    public static final class Handler implements IMessageHandler<Message, IMessage> {

        @Override
        public IMessage onMessage(Message message, MessageContext context) {
            GTNHExtraNerf.proxy.receiveNetherHeat(message.heat, message.level);
            return null;
        }
    }
}
