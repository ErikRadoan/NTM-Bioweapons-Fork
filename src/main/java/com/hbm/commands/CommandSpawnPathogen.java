package com.hbm.commands;

import com.hbm.extprop.HbmLivingProps;
import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenRegistry;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Spawns a random natural host for the given pathogen and infects it.
 * Usage: /ntmspawnpathogen <pathogenId>
 */
public class CommandSpawnPathogen extends CommandBase {

    private final Random rand = new Random();

    @Override
    public String getCommandName() {
        return "ntmspawnpathogen";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/ntmspawnpathogen <pathogen> - spawns a random natural host infected with the pathogen";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if(args.length < 1) {
            sender.addChatMessage(new ChatComponentText("Usage: /ntmspawnpathogen <pathogen>"));
            return;
        }

        String id = args[0].toLowerCase();
        Pathogen pathogen = PathogenRegistry.createPathogen(id);
        if(pathogen == null) {
            sender.addChatMessage(new ChatComponentText("Unknown pathogen: " + id));
            return;
        }

        List<String> hosts = pathogen.getNaturalHosts();
        if(hosts.isEmpty()) {
            sender.addChatMessage(new ChatComponentText("Pathogen has no natural hosts defined."));
            return;
        }

        // Pick a random host class name
        String hostClassName = hosts.get(rand.nextInt(hosts.size()));
        try {
            Class<?> clazz = Class.forName(hostClassName);
            if(!EntityAnimal.class.isAssignableFrom(clazz)) {
                sender.addChatMessage(new ChatComponentText("Host is not an animal: " + hostClassName));
                return;
            }

            World world = sender.getEntityWorld();
            // Spawn near the sender
            int x = (int)Math.floor(sender.getPlayerCoordinates().posX) + rand.nextInt(5) - 2;
            int y = (int)Math.floor(sender.getPlayerCoordinates().posY);
            int z = (int)Math.floor(sender.getPlayerCoordinates().posZ) + rand.nextInt(5) - 2;

            EntityAnimal animal = (EntityAnimal) clazz.getConstructor(World.class).newInstance(world);
            animal.setPosition(x + 0.5, y, z + 0.5);
            world.spawnEntityInWorld(animal);

            // Infect with a fresh instance of the pathogen
            Pathogen fresh = PathogenRegistry.createPathogen(id);
            if(fresh != null) {
                HbmLivingProps.addPathogen(animal, fresh);
                sender.addChatMessage(new ChatComponentText("Spawned infected host: " + hostClassName));
            } else {
                sender.addChatMessage(new ChatComponentText("Failed to create pathogen instance."));
            }
        } catch(Exception e) {
            sender.addChatMessage(new ChatComponentText("Failed to spawn host: " + e.getMessage()));
        }
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2; // OP
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if(args.length == 1) {
            return new ArrayList<>(PathogenRegistry.getAllPathogenIds());
        }
        return null;
    }
}

