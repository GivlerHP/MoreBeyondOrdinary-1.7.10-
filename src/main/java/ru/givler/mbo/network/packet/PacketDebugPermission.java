package ru.givler.mbo.network.packet;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import ru.givler.mbo.client.handler.AriamisDebugOverlay;
import ru.givler.mbo.network.EditorPacketAccess;
import ru.givler.mbo.network.PacketManager;

public final class PacketDebugPermission implements IMessage {
  private int requestId;
  private boolean allowed;

  public PacketDebugPermission() {}

  public PacketDebugPermission(int requestId, boolean allowed) {
    this.requestId = requestId;
    this.allowed = allowed;
  }

  @Override
  public void fromBytes(ByteBuf buffer) {
    requestId = buffer.readInt();
    allowed = buffer.readBoolean();
  }

  @Override
  public void toBytes(ByteBuf buffer) {
    buffer.writeInt(requestId);
    buffer.writeBoolean(allowed);
  }

  public static final class Request implements IMessage {
    private int requestId;

    public Request() {}

    public Request(int requestId) {
      this.requestId = requestId;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
      requestId = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
      buffer.writeInt(requestId);
    }
  }

  public static final class ServerHandler implements IMessageHandler<Request, IMessage> {
    @Override
    public IMessage onMessage(Request message, MessageContext context) {
      EntityPlayerMP player = context.getServerHandler().playerEntity;
      EditorPacketAccess.schedule(context, () -> {
        // Match the server-side permission used by the F3+F4 gamemode menu.
        boolean allowed = player.canCommandSenderUseCommand(2, "gamemode");
        PacketManager.INSTANCE.sendTo(new PacketDebugPermission(message.requestId, allowed), player);
      });
      return null;
    }
  }

  public static final class ClientHandler implements IMessageHandler<PacketDebugPermission, IMessage> {
    @Override
    public IMessage onMessage(PacketDebugPermission message, MessageContext context) {
      EditorPacketAccess.scheduleClient(
          () -> AriamisDebugOverlay.INSTANCE.permission(message.requestId, message.allowed));
      return null;
    }
  }
}
