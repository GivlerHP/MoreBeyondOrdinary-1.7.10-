package ru.givler.mbo.network.packet;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.network.EditorPacketAccess;

public final class PacketSelectCreatureForm implements IMessage {
  private String form;

  public PacketSelectCreatureForm() {}

  public PacketSelectCreatureForm(String form) {
    this.form = form;
  }

  @Override public void toBytes(ByteBuf buffer) {
    ByteBufUtils.writeUTF8String(buffer, form);
  }

  @Override public void fromBytes(ByteBuf buffer) {
    form = ByteBufUtils.readUTF8String(buffer);
  }

  public static final class Handler implements IMessageHandler<PacketSelectCreatureForm, IMessage> {
    @Override public IMessage onMessage(PacketSelectCreatureForm packet, MessageContext context) {
      EditorPacketAccess.schedule(context, () -> MoreBeyondOrdinary.proxy.creatureForms.select(
          context.getServerHandler().playerEntity, packet.form));
      return null;
    }
  }
}
