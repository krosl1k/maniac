package com.example.maniac;

import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameType;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class Game {
    private static final String TEAM = "mn_survivors";

    private boolean running;
    private int ticksLeft;
    private UUID maniac;
    private final Set<UUID> survivors = new HashSet<>();
    private final Set<UUID> dead = new HashSet<>();
    /** \u0418\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0438 \u0440\u0435\u0436\u0438\u043c \u0434\u043e \u0438\u0433\u0440\u044b: \u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u044e\u0442\u0441\u044f \u043f\u043e\u0441\u043b\u0435 \u043d\u0435\u0451. */
    private final Map<UUID, NBTTagList> inventories = new HashMap<>();
    private final Map<UUID, GameType> modes = new HashMap<>();
    private BlockPos maniacPoint, survivorPoint;

    void setPoint(boolean forManiac, EntityPlayerMP player) {
        if (forManiac) maniacPoint = player.getPosition();
        else survivorPoint = player.getPosition();
        player.sendMessage(new TextComponentString("\u0422\u043e\u0447\u043a\u0430 \u0441\u0442\u0430\u0440\u0442\u0430 \u0441\u043e\u0445\u0440\u0430\u043d\u0435\u043d\u0430"));
    }

    void start(MinecraftServer server, int minutes) throws CommandException {
        if (running) throw new CommandException("\u0418\u0433\u0440\u0430 \u0443\u0436\u0435 \u0438\u0434\u0451\u0442: /maniac stop");
        List<EntityPlayerMP> players = new ArrayList<>(server.getPlayerList().getPlayers());
        if (players.size() < 2) throw new CommandException("\u041d\u0443\u0436\u043d\u043e \u043c\u0438\u043d\u0438\u043c\u0443\u043c 2 \u0438\u0433\u0440\u043e\u043a\u0430");

        reset();
        EntityPlayerMP chosen = players.get(new Random().nextInt(players.size()));
        maniac = chosen.getUniqueID();
        running = true;
        ticksLeft = minutes * 60 * 20;

        Scoreboard board = server.getWorld(0).getScoreboard();
        ScorePlayerTeam team = board.getTeam(TEAM);
        if (team == null) team = board.createTeam(TEAM);
        team.setNameTagVisibility(Team.EnumVisible.HIDE_FOR_OTHER_TEAMS);

        for (EntityPlayerMP p : players) {
            UUID id = p.getUniqueID();
            // \u0435\u0441\u043b\u0438 \u0441\u0442\u0430\u0440\u044b\u0439 \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0435\u0449\u0451 \u043d\u0435 \u0432\u0435\u0440\u043d\u0443\u043b\u0438, \u043d\u0435 \u0437\u0430\u0442\u0438\u0440\u0430\u0435\u043c \u0435\u0433\u043e
            if (!inventories.containsKey(id)) {
                inventories.put(id, p.inventory.writeToNBT(new NBTTagList()));
                modes.put(id, p.interactionManager.getGameType());
            }
            p.inventory.clear();
            p.clearActivePotions();
            p.setHealth(p.getMaxHealth());
            p.getFoodStats().setFoodLevel(20);
            p.setGameType(GameType.ADVENTURE);
            boolean isManiac = id.equals(maniac);
            BlockPos point = isManiac ? maniacPoint : survivorPoint;
            if (point != null && p.dimension == 0) {
                p.setPositionAndUpdate(point.getX() + 0.5, point.getY(), point.getZ() + 0.5);
            }
            if (isManiac) {
                giveSword(p);
                effect(p, MobEffects.SLOWNESS, 10, 255);
                effect(p, MobEffects.BLINDNESS, 10, 0);
                effect(p, MobEffects.JUMP_BOOST, 10, 128);
                title(p, TextFormatting.DARK_RED + "\u0422\u044b \u2014 \u043c\u0430\u043d\u044c\u044f\u043a", "\u041f\u043e\u0439\u043c\u0430\u0439 \u0432\u0441\u0435\u0445");
            } else {
                survivors.add(id);
                board.addPlayerToTeam(p.getName(), TEAM);
                title(p, TextFormatting.GREEN + "\u0422\u044b \u2014 \u0432\u044b\u0436\u0438\u0432\u0448\u0438\u0439", "\u041f\u0440\u043e\u0434\u0435\u0440\u0436\u0438\u0441\u044c " + minutes + " \u043c\u0438\u043d.");
            }
        }
    }

    void stop(MinecraftServer server) {
        if (running) finish(server, TextFormatting.YELLOW + "\u0418\u0433\u0440\u0430 \u043e\u0441\u0442\u0430\u043d\u043e\u0432\u043b\u0435\u043d\u0430");
    }

    private void finish(MinecraftServer server, String message) {
        running = false;
        Scoreboard board = server.getWorld(0).getScoreboard();
        ScorePlayerTeam team = board.getTeam(TEAM);
        if (team != null) board.removeTeam(team);
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
            title(p, message, "");
            restore(p);
        }
        survivors.clear();
        dead.clear();
        maniac = null;
    }

    void reset() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (running && server != null) finish(server, "");
    }

    private void restore(EntityPlayerMP p) {
        if (!p.isEntityAlive()) return; // \u0432\u0435\u0440\u043d\u0451\u043c \u043f\u043e\u0441\u043b\u0435 \u0432\u043e\u0437\u0440\u043e\u0436\u0434\u0435\u043d\u0438\u044f
        NBTTagList items = inventories.remove(p.getUniqueID());
        if (items == null) return;
        p.inventory.clear();
        p.inventory.readFromNBT(items);
        p.clearActivePotions();
        p.setGameType(modes.remove(p.getUniqueID()));
        p.inventoryContainer.detectAndSendChanges();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!running || event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        ticksLeft--;

        int alive = 0;
        for (UUID id : survivors) {
            if (!dead.contains(id) && server.getPlayerList().getPlayerByUUID(id) != null) alive++;
        }
        if (server.getPlayerList().getPlayerByUUID(maniac) == null) {
            finish(server, TextFormatting.GREEN + "\u041c\u0430\u043d\u044c\u044f\u043a \u0432\u044b\u0448\u0435\u043b. \u0412\u044b\u0436\u0438\u0432\u0448\u0438\u0435 \u043f\u043e\u0431\u0435\u0434\u0438\u043b\u0438");
        } else if (alive == 0) {
            finish(server, TextFormatting.DARK_RED + "\u041c\u0430\u043d\u044c\u044f\u043a \u043f\u043e\u0431\u0435\u0434\u0438\u043b");
        } else if (ticksLeft <= 0) {
            finish(server, TextFormatting.GREEN + "\u0412\u044b\u0436\u0438\u0432\u0448\u0438\u0435 \u043f\u043e\u0431\u0435\u0434\u0438\u043b\u0438");
        } else if (ticksLeft % 20 == 0) {
            int sec = ticksLeft / 20;
            String text = String.format("\u0412\u0440\u0435\u043c\u044f %d:%02d  |  \u0412\u044b\u0436\u0438\u0432\u0448\u0438\u0445: %d", sec / 60, sec % 60, alive);
            for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
                p.sendStatusMessage(new TextComponentString(text), true);
                if (dead.contains(p.getUniqueID())) effect(p, MobEffects.INVISIBILITY, 3, 0);
            }
        }
    }

    /** \u041f\u043e\u0433\u0438\u0431\u0448\u0438\u0435 \u043d\u0435 \u0431\u044c\u044e\u0442 \u0438 \u043d\u0435 \u043f\u043e\u043b\u0443\u0447\u0430\u044e\u0442 \u0443\u0440\u043e\u043d, \u0432\u044b\u0436\u0438\u0432\u0448\u0438\u0435 \u043d\u0435 \u0431\u044c\u044e\u0442 \u0434\u0440\u0443\u0433 \u0434\u0440\u0443\u0433\u0430. */
    @SubscribeEvent
    public void attack(LivingAttackEvent event) {
        if (!running || !(event.getEntityLiving() instanceof EntityPlayer)) return;
        UUID victim = event.getEntityLiving().getUniqueID();
        if (dead.contains(victim)) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().getTrueSource() instanceof EntityPlayer) {
            UUID attacker = event.getSource().getTrueSource().getUniqueID();
            if (dead.contains(attacker) || (survivors.contains(attacker) && survivors.contains(victim))) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void damage(LivingDamageEvent event) {
        if (!running || event.getAmount() <= 0 || !(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer p = (EntityPlayer) event.getEntityLiving();
        if (p.getUniqueID().equals(maniac)) {
            effect(p, MobEffects.SLOWNESS, 5, 1);
        } else if (survivors.contains(p.getUniqueID())) {
            effect(p, MobEffects.SPEED, 5, 1);
        }
    }

    /** \u041c\u0435\u0447 \u043c\u0430\u043d\u044c\u044f\u043a\u0430 \u043d\u0435 \u0432\u044b\u043f\u0430\u0434\u0430\u0435\u0442 \u043f\u0440\u0438 \u0441\u043c\u0435\u0440\u0442\u0438. */
    @SubscribeEvent
    public void drops(PlayerDropsEvent event) {
        if (running) event.setCanceled(true);
    }

    /** \u041c\u0438\u0440 \u0437\u0430\u043a\u0440\u044b\u0442: \u0437\u0430\u0431\u044b\u0432\u0430\u0435\u043c \u0432\u0441\u0451, \u0447\u0442\u043e \u043a \u043d\u0435\u043c\u0443 \u043e\u0442\u043d\u043e\u0441\u0438\u043b\u043e\u0441\u044c. */
    void forget() {
        running = false;
        inventories.clear();
        modes.clear();
        maniacPoint = survivorPoint = null;
    }

    @SubscribeEvent
    public void death(LivingDeathEvent event) {
        if (running && survivors.contains(event.getEntityLiving().getUniqueID())) {
            dead.add(event.getEntityLiving().getUniqueID());
        }
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        if (!running) {
            restore(p); // \u0438\u0433\u0440\u0430 \u0437\u0430\u043a\u043e\u043d\u0447\u0438\u043b\u0430\u0441\u044c, \u043f\u043e\u043a\u0430 \u0438\u0433\u0440\u043e\u043a \u0431\u044b\u043b \u043d\u0430 \u044d\u043a\u0440\u0430\u043d\u0435 \u0441\u043c\u0435\u0440\u0442\u0438
        } else if (dead.contains(p.getUniqueID())) {
            p.setGameType(GameType.ADVENTURE);
            effect(p, MobEffects.INVISIBILITY, 3, 0);
            title(p, TextFormatting.RED + "\u0422\u044b \u043f\u043e\u0433\u0438\u0431", "\u041d\u0430\u0431\u043b\u044e\u0434\u0430\u0439 \u0437\u0430 \u0438\u0433\u0440\u043e\u0439");
        } else if (p.getUniqueID().equals(maniac)) {
            p.setGameType(GameType.ADVENTURE);
            giveSword(p);
        }
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!running && event.player instanceof EntityPlayerMP) restore((EntityPlayerMP) event.player);
    }

    private static void giveSword(EntityPlayer p) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Unbreakable", true);
        sword.setTagCompound(tag);
        p.inventory.addItemStackToInventory(sword);
    }

    private static void effect(EntityPlayer p, Potion potion, int seconds, int level) {
        p.addPotionEffect(new PotionEffect(potion, seconds * 20, level, false, false));
    }

    private static void title(EntityPlayerMP p, String title, String subtitle) {
        p.connection.sendPacket(new SPacketTitle(10, 60, 20));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE, new TextComponentString(subtitle)));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE, new TextComponentString(title)));
    }
}
