package avo;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;

public class Command_ extends CommandBase {
    @Override public String getName() { return "avo"; }
    @Override public String getUsage(ICommandSender s) { return "/avo <call|reset|выбор>"; }
    @Override public int getRequiredPermissionLevel() { return 0; }
    @Override public boolean checkPermission(MinecraftServer server, ICommandSender s) { return true; }

    @Override
    public void execute(MinecraftServer server, ICommandSender s, String[] args) throws CommandException {
        if (args.length > 0 && s instanceof EntityPlayer) Story.choose((EntityPlayer) s, args[0]);
    }
}
