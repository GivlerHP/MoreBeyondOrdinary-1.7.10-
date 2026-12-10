package ru.givler.mbo.network.packet;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.network.EditorPacketAccess;

public final class PacketCreatureForm implements IMessage {
  private UUID owner;
  private String form;
  private boolean flying;

  public PacketCreatureForm() {}

  public PacketCreatureForm(UUID owner, String form, boolean flying) {
    this.owner = owner;
    this.form = form;
    this.flying = flying;
  }

  public String form() { return form; }

  public boolean flying() { return flying; }

  @Override public void toBytes(ByteBuf buffer) {
    buffer.writeLong(owner.getMostSignificantBits());
    buffer.writeLong(owner.getLeastSignificantBits());
    ByteBufUtils.writeUTF8String(buffer, form);
    buffer.writeBoolean(flying);
  }

  @Override public void fromBytes(ByteBuf buffer) {
    owner = new UUID(buffer.readLong(), buffer.readLong());
    form = ByteBufUtils.readUTF8String(buffer);
    flying = buffer.readBoolean();
  }

  public static final class Handler implements IMessageHandler<PacketCreatureForm, IMessage> {
    @Override public IMessage onMessage(PacketCreatureForm packet, MessageContext context) {
      EditorPacketAccess.scheduleClient(() ->
          MoreBeyondOrdinary.proxy.creatureForm(packet.owner, packet.form, packet.flying));
      return null;
    }
  }
}
