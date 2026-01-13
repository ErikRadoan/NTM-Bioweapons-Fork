package com.hbm.commands;

import com.hbm.extprop.HbmLivingProps;
import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenRegistry;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;

import java.util.ArrayList;
import java.util.List;

/**
 * Debug command to infect entities with pathogens for testing
 */
public class CommandInfect extends CommandBase {

	@Override
	public String getCommandName() {
		return "ntminfect";
	}

	@Override
	public String getCommandUsage(ICommandSender sender) {
		return "/ntminfect <pathogen> - Infects you with the specified pathogen";
	}

	@Override
	public void processCommand(ICommandSender sender, String[] args) {
		if(!(sender instanceof EntityPlayer)) {
			sender.addChatMessage(new ChatComponentText("This command can only be used by players"));
			return;
		}

		EntityPlayer player = (EntityPlayer) sender;

		if(args.length < 1) {
			sender.addChatMessage(new ChatComponentText("Usage: /ntminfect <pathogen>"));
			sender.addChatMessage(new ChatComponentText("Available pathogens: " + String.join(", ", PathogenRegistry.getAllPathogenIds())));
			return;
		}

		String pathogenType = args[0].toLowerCase();

		// Try to create the pathogen from registry
		Pathogen pathogen = PathogenRegistry.createPathogen(pathogenType);

		if(pathogen != null) {
			HbmLivingProps.addPathogen(player, pathogen);
			sender.addChatMessage(new ChatComponentText("You have been infected with " + pathogenType + "!"));
		} else {
			sender.addChatMessage(new ChatComponentText("Unknown pathogen: " + pathogenType));
			sender.addChatMessage(new ChatComponentText("Available pathogens: " + String.join(", ", PathogenRegistry.getAllPathogenIds())));
		}
	}

	@Override
	public int getRequiredPermissionLevel() {
		return 2; // Requires OP permission
	}

	@Override
	public List addTabCompletionOptions(ICommandSender sender, String[] args) {
		if(args.length == 1) {
			return new ArrayList<>(PathogenRegistry.getAllPathogenIds());
		}
		return null;
	}
}

