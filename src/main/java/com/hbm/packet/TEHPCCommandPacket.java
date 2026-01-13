package com.hbm.packet;

import com.hbm.tileentity.machine.TileEntityDecoComputer;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public class TEHPCCommandPacket implements IMessage {

    int x;
    int y;
    int z;
    String command;

    public TEHPCCommandPacket() {}

    public TEHPCCommandPacket(int x, int y, int z, String command) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.command = command;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();

        int length = buf.readInt();
        byte[] bytes = new byte[length];
        buf.readBytes(bytes);
        command = new String(bytes);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);

        byte[] bytes = command.getBytes();
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
    }

    public static class Handler implements IMessageHandler<TEHPCCommandPacket, IMessage> {

        @Override
        public IMessage onMessage(TEHPCCommandPacket message, MessageContext ctx) {
            EntityPlayer player = ctx.getServerHandler().playerEntity;
            World world = player.worldObj;

            if(world != null) {
                TileEntity te = world.getTileEntity(message.x, message.y, message.z);
                if(te instanceof TileEntityDecoComputer) {
                    TileEntityDecoComputer computer = (TileEntityDecoComputer) te;
                    computer.executeCommand(message.command);
                }
            }

            return null;
        }
    }
}

