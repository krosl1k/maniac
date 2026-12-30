package com.example.maniac;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;

@Mod(modid = "maniacmode", name = "Escape The Maniac", version = "1.0",
     acceptableRemoteVersions = "*", acceptedMinecraftVersions = "[1.12.2]")
public class ManiacMod {
    static final Game GAME = new Game();

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(GAME);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new Cmd());
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        GAME.reset();
        GAME.forget();
    }

    private static final class Cmd extends CommandBase {
        @Override
        public String getName() {
            return "maniac";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "/maniac start [\u043c\u0438\u043d\u0443\u0442\u044b] | stop | point <maniac|survivors>";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 2;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (args.length >= 1 && args[0].equals("start")) {
                int minutes = args.length > 1 ? parseInt(args[1], 1, 60) : 5;
                GAME.start(server, minutes);
            } else if (args.length == 1 && args[0].equals("stop")) {
                GAME.stop(server);
            } else if (args.length == 2 && args[0].equals("point")) {
                GAME.setPoint(args[1].equals("maniac"), getCommandSenderAsPlayer(sender));
            } else {
                throw new WrongUsageException(getUsage(sender));
            }
        }
    }
}
