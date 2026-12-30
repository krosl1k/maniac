package com.example.maniac;

import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.block.material.Material;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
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
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class Game {
    private static final int STUN_SECONDS = 3;
    private static final String TEAM = "mn_survivors";
    private static final String[] PISTOLS = {"pistol", "glock", "1911", "deagle", "desert_eagle", "deserteagle",
            "makarov", "p226", "p220", "p250", "p99", "usp", "beretta", "m9a", "fiveseven", "five_seven",
            "revolver", "python", "magnum", "walther", "ppk", "mp443", "tt33", "cz75", "g17", "g18", "g19"};

    private boolean running;
    /** \u041e\u0433\u043b\u0443\u0448\u0451\u043d\u043d\u044b\u0435 \u0438\u0433\u0440\u043e\u043a\u0438 \u0438 \u0442\u0438\u043a, \u043d\u0430 \u043a\u043e\u0442\u043e\u0440\u043e\u043c \u043e\u0433\u043b\u0443\u0448\u0435\u043d\u0438\u0435 \u0437\u0430\u043a\u043e\u043d\u0447\u0438\u0442\u0441\u044f. */
    private final Map<UUID, Integer> stunned = new HashMap<>();
    private int ticks;
    private UUID maniac;
    private final Set<UUID> survivors = new HashSet<>();
    private final Set<UUID> dead = new HashSet<>();
    /** \u0418\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0438 \u0440\u0435\u0436\u0438\u043c \u0434\u043e \u0438\u0433\u0440\u044b: \u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u044e\u0442\u0441\u044f \u043f\u043e\u0441\u043b\u0435 \u043d\u0435\u0451. */
    private final Map<UUID, NBTTagList> inventories = new HashMap<>();
    private final Map<UUID, GameType> modes = new HashMap<>();
    private BlockPos maniacPoint, survivorPoint, exitFirst, areaFirst;
    private final Random random = new Random();

    /** pos1 \u0438 pos2 \u0437\u0430\u0434\u0430\u044e\u0442 \u0434\u0432\u0430 \u043f\u0440\u043e\u0442\u0438\u0432\u043e\u043f\u043e\u043b\u043e\u0436\u043d\u044b\u0445 \u0443\u0433\u043b\u0430 \u0437\u043e\u043d\u044b \u043f\u043e\u0431\u0435\u0433\u0430. */
    void exit(String action, EntityPlayerMP player) throws CommandException {
        if (player.dimension != 0) throw new CommandException("\u0417\u043e\u043d\u044b \u043f\u043e\u0431\u0435\u0433\u0430 \u0440\u0430\u0431\u043e\u0442\u0430\u044e\u0442 \u0442\u043e\u043b\u044c\u043a\u043e \u0432 \u043e\u0431\u044b\u0447\u043d\u043e\u043c \u043c\u0438\u0440\u0435");
        Zones zones = Zones.get(player.getServerWorld());
        String message;
        if (action.equals("pos1")) {
            exitFirst = player.getPosition();
            message = "\u041f\u0435\u0440\u0432\u044b\u0439 \u0443\u0433\u043e\u043b \u0441\u043e\u0445\u0440\u0430\u043d\u0451\u043d. \u0412\u0441\u0442\u0430\u043d\u044c\u0442\u0435 \u0432 \u0434\u0440\u0443\u0433\u043e\u0439 \u0438 \u0432\u0432\u0435\u0434\u0438\u0442\u0435 /maniac exit pos2";
        } else if (action.equals("pos2")) {
            if (exitFirst == null) throw new CommandException("\u0421\u043d\u0430\u0447\u0430\u043b\u0430 /maniac exit pos1");
            zones.add(exitFirst, player.getPosition().up());
            exitFirst = null;
            message = "\u0417\u043e\u043d\u0430 \u043f\u043e\u0431\u0435\u0433\u0430 \u0441\u043e\u0437\u0434\u0430\u043d\u0430. \u0412\u0441\u0435\u0433\u043e \u0437\u043e\u043d: " + zones.count();
        } else if (action.equals("clear")) {
            zones.clear();
            message = "\u0412\u0441\u0435 \u0437\u043e\u043d\u044b \u043f\u043e\u0431\u0435\u0433\u0430 \u0443\u0434\u0430\u043b\u0435\u043d\u044b";
        } else {
            throw new CommandException("/maniac exit <pos1|pos2|clear>");
        }
        player.sendMessage(new TextComponentString(message));
    }

    void setPoint(boolean forManiac, EntityPlayerMP player) {
        if (forManiac) maniacPoint = player.getPosition();
        else survivorPoint = player.getPosition();
        player.sendMessage(new TextComponentString("\u0422\u043e\u0447\u043a\u0430 \u0441\u0442\u0430\u0440\u0442\u0430 \u0441\u043e\u0445\u0440\u0430\u043d\u0435\u043d\u0430"));
    }

    void setManiac(MinecraftServer server, EntityPlayerMP admin, String name) {
        Zones zones = Zones.get(server.getWorld(0));
        zones.maniacName = name;
        zones.markDirty();
        admin.sendMessage(new TextComponentString("\u041c\u0430\u043d\u044c\u044f\u043a\u043e\u043c \u0431\u0443\u0434\u0435\u0442: " + name));
    }

    void setDamage(MinecraftServer server, EntityPlayerMP admin, int damage) {
        Zones zones = Zones.get(server.getWorld(0));
        zones.swordDamage = damage;
        zones.markDirty();
        admin.sendMessage(new TextComponentString("\u0423\u0440\u043e\u043d \u043c\u0435\u0447\u0430 \u043c\u0430\u043d\u044c\u044f\u043a\u0430: " + damage + " (\u0434\u0435\u0439\u0441\u0442\u0432\u0443\u0435\u0442 \u0441\u043e \u0441\u043b\u0435\u0434\u0443\u044e\u0449\u0435\u0439 \u0432\u044b\u0434\u0430\u0447\u0438)"));
    }

    /** pos1 \u0438 pos2 \u0437\u0430\u0434\u0430\u044e\u0442 \u043e\u0431\u043b\u0430\u0441\u0442\u044c, \u0432 \u043a\u043e\u0442\u043e\u0440\u043e\u0439 \u043f\u043e\u044f\u0432\u043b\u044f\u044e\u0442\u0441\u044f \u0432\u044b\u0436\u0438\u0432\u0448\u0438\u0435. */
    void area(String action, EntityPlayerMP player) throws CommandException {
        if (player.dimension != 0) throw new CommandException("\u041e\u0431\u043b\u0430\u0441\u0442\u044c \u0440\u0430\u0431\u043e\u0442\u0430\u0435\u0442 \u0442\u043e\u043b\u044c\u043a\u043e \u0432 \u043e\u0431\u044b\u0447\u043d\u043e\u043c \u043c\u0438\u0440\u0435");
        Zones zones = Zones.get(player.getServerWorld());
        String message;
        if (action.equals("pos1")) {
            areaFirst = player.getPosition();
            message = "\u041f\u0435\u0440\u0432\u044b\u0439 \u0443\u0433\u043e\u043b \u0441\u043e\u0445\u0440\u0430\u043d\u0451\u043d. \u0412\u0441\u0442\u0430\u043d\u044c\u0442\u0435 \u0432 \u0434\u0440\u0443\u0433\u043e\u0439 \u0438 \u0432\u0432\u0435\u0434\u0438\u0442\u0435 /maniac area pos2";
        } else if (action.equals("pos2")) {
            if (areaFirst == null) throw new CommandException("\u0421\u043d\u0430\u0447\u0430\u043b\u0430 /maniac area pos1");
            BlockPos a = areaFirst, b = player.getPosition();
            zones.area = new int[] {
                    Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                    Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ())};
            zones.markDirty();
            areaFirst = null;
            message = "\u041e\u0431\u043b\u0430\u0441\u0442\u044c \u043f\u043e\u044f\u0432\u043b\u0435\u043d\u0438\u044f \u0432\u044b\u0436\u0438\u0432\u0448\u0438\u0445 \u0441\u043e\u0445\u0440\u0430\u043d\u0435\u043d\u0430";
        } else if (action.equals("clear")) {
            zones.area = new int[0];
            zones.markDirty();
            message = "\u041e\u0431\u043b\u0430\u0441\u0442\u044c \u043f\u043e\u044f\u0432\u043b\u0435\u043d\u0438\u044f \u0443\u0434\u0430\u043b\u0435\u043d\u0430";
        } else {
            throw new CommandException("/maniac area <pos1|pos2|clear>");
        }
        player.sendMessage(new TextComponentString(message));
    }

    /** \u0421\u043b\u0443\u0447\u0430\u0439\u043d\u043e\u0435 \u043c\u0435\u0441\u0442\u043e \u0432 \u043e\u0431\u043b\u0430\u0441\u0442\u0438: \u0442\u0432\u0451\u0440\u0434\u044b\u0439 \u043f\u043e\u043b \u0438 \u0434\u0432\u0430 \u0441\u0432\u043e\u0431\u043e\u0434\u043d\u044b\u0445 \u0431\u043b\u043e\u043a\u0430 \u043d\u0430\u0434 \u043d\u0438\u043c. */
    private BlockPos randomSpot(World world, int[] a) {
        for (int attempt = 0; attempt < 200; attempt++) {
            int x = a[0] + random.nextInt(a[3] - a[0] + 1);
            int z = a[2] + random.nextInt(a[5] - a[2] + 1);
            for (int y = a[4] + 2; y >= a[1] - 3; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (world.getBlockState(pos.down()).getMaterial().blocksMovement() && free(world, pos)
                        && free(world, pos.up())) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static boolean free(World world, BlockPos pos) {
        Material material = world.getBlockState(pos).getMaterial();
        return !material.blocksMovement() && !material.isLiquid();
    }

    void start(MinecraftServer server) throws CommandException {
        if (running) throw new CommandException("\u0418\u0433\u0440\u0430 \u0443\u0436\u0435 \u0438\u0434\u0451\u0442: /maniac stop");
        List<EntityPlayerMP> players = new ArrayList<>(server.getPlayerList().getPlayers());
        if (players.size() < 2) throw new CommandException("\u041d\u0443\u0436\u043d\u043e \u043c\u0438\u043d\u0438\u043c\u0443\u043c 2 \u0438\u0433\u0440\u043e\u043a\u0430");

        if (Zones.get(server.getWorld(0)).count() == 0) {
            throw new CommandException("\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0441\u043e\u0437\u0434\u0430\u0439\u0442\u0435 \u0432\u044b\u0445\u043e\u0434: /maniac exit pos1 \u0438 pos2");
        }
        Zones settings = Zones.get(server.getWorld(0));
        EntityPlayerMP chosen = server.getPlayerList().getPlayerByUsername(settings.maniacName);
        if (chosen == null) {
            throw new CommandException("\u041d\u0430\u0437\u043d\u0430\u0447\u044c\u0442\u0435 \u043c\u0430\u043d\u044c\u044f\u043a\u0430 \u0438\u0437 \u0442\u0435\u0445, \u043a\u0442\u043e \u0432 \u0438\u0433\u0440\u0435: /maniac set <\u043d\u0438\u043a>");
        }
        reset();
        maniac = chosen.getUniqueID();
        running = true;
        ticks = 0;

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
            if (!isManiac && settings.area.length == 6) {
                BlockPos spot = randomSpot(server.getWorld(0), settings.area);
                if (spot != null) point = spot;
            }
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
                title(p, TextFormatting.GREEN + "\u0422\u044b \u2014 \u0432\u044b\u0436\u0438\u0432\u0448\u0438\u0439", "\u041d\u0430\u0439\u0434\u0438 \u0432\u044b\u0445\u043e\u0434 \u0438 \u0441\u0431\u0435\u0433\u0438");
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
        stunned.clear();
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
        ticks++;

        // \u043e\u0433\u043b\u0443\u0448\u0435\u043d\u0438\u0435 \u043f\u0440\u043e\u0448\u043b\u043e: \u0435\u0449\u0451 \u043d\u0435\u043c\u043d\u043e\u0433\u043e \u043f\u0440\u0438\u0445\u0440\u0430\u043c\u044b\u0432\u0430\u0435\u0442
        for (Iterator<Map.Entry<UUID, Integer>> it = stunned.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> entry = it.next();
            if (ticks < entry.getValue()) continue;
            EntityPlayerMP p = server.getPlayerList().getPlayerByUUID(entry.getKey());
            if (p != null && p.isEntityAlive()) effect(p, MobEffects.SLOWNESS, 5, 1);
            it.remove();
        }

        int alive = 0;
        EntityPlayerMP escaped = null;
        Zones zones = Zones.get(server.getWorld(0));
        for (UUID id : survivors) {
            EntityPlayerMP p = server.getPlayerList().getPlayerByUUID(id);
            if (dead.contains(id) || p == null || !p.isEntityAlive()) continue;
            alive++;
            if (p.dimension == 0 && zones.touches(p.getEntityBoundingBox())) escaped = p;
        }
        if (escaped != null) {
            escape(server, escaped);
            return;
        }
        if (server.getPlayerList().getPlayerByUUID(maniac) == null) {
            finish(server, TextFormatting.GREEN + "\u041c\u0430\u043d\u044c\u044f\u043a \u0432\u044b\u0448\u0435\u043b. \u0412\u044b\u0436\u0438\u0432\u0448\u0438\u0435 \u043f\u043e\u0431\u0435\u0434\u0438\u043b\u0438");
        } else if (alive == 0) {
            finish(server, TextFormatting.DARK_RED + "\u041c\u0430\u043d\u044c\u044f\u043a \u043f\u043e\u0431\u0435\u0434\u0438\u043b");
        } else if (ticks % 20 == 0) {
            String text = "\u0412\u044b\u0436\u0438\u0432\u0448\u0438\u0445: " + alive;
            for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
                p.sendStatusMessage(new TextComponentString(text), true);
                if (dead.contains(p.getUniqueID())) effect(p, MobEffects.INVISIBILITY, 3, 0);
            }
        }
    }

    /** \u041a\u0442\u043e-\u0442\u043e \u0432\u044b\u0431\u0440\u0430\u043b\u0441\u044f: \u0440\u0430\u0443\u043d\u0434 \u043e\u043a\u043e\u043d\u0447\u0435\u043d, \u043e\u0441\u0442\u0430\u043b\u044c\u043d\u044b\u0435 \u043e\u0441\u0442\u0430\u043b\u0438\u0441\u044c. */
    private void escape(MinecraftServer server, EntityPlayerMP winner) {
        List<EntityPlayerMP> players = new ArrayList<>(server.getPlayerList().getPlayers());
        String name = winner.getName();
        UUID winnerId = winner.getUniqueID();
        Set<UUID> others = new HashSet<>(survivors);
        finish(server, "");
        for (EntityPlayerMP p : players) {
            if (p.getUniqueID().equals(winnerId)) {
                title(p, TextFormatting.GREEN + "\u0422\u044b \u0441\u0431\u0435\u0436\u0430\u043b!", "\u041f\u043e\u0431\u0435\u0434\u0430");
            } else if (others.contains(p.getUniqueID())) {
                title(p, TextFormatting.RED + "\u0422\u044b \u043e\u0441\u0442\u0430\u043b\u0441\u044f", name + " \u0441\u0431\u0435\u0436\u0430\u043b \u0431\u0435\u0437 \u0442\u0435\u0431\u044f");
            } else {
                title(p, TextFormatting.YELLOW + name + " \u0441\u0431\u0435\u0436\u0430\u043b!", "");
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
        Entity source = event.getSource().getTrueSource();
        ItemStack weapon = source instanceof EntityPlayer ? ((EntityPlayer) source).getHeldItemMainhand() : ItemStack.EMPTY;
        String id = weapon.isEmpty() ? "" : String.valueOf(weapon.getItem().getRegistryName());

        if (p.getUniqueID().equals(maniac)) {
            int seconds = 5;
            if (id.equals("nzsmod:bate")) seconds = 10;
            else if (id.equals("nzsmod:fryingpan") || isPistol(weapon)) seconds = 20;
            effect(p, MobEffects.SLOWNESS, seconds, 1);
        } else if (survivors.contains(p.getUniqueID())) {
            if (event.getSource() == DamageSource.FALL) { // \u043f\u043e\u0434\u0432\u0435\u0440\u043d\u0443\u043b \u043d\u043e\u0433\u0443
                effect(p, MobEffects.SLOWNESS, 8, 1);
            } else {
                effect(p, MobEffects.SPEED, 5, 1);
            }
        }
    }

    /** \u041f\u0438\u0441\u0442\u043e\u043b\u0435\u0442 \u0438\u0437 Modern Warfare: \u043a\u043b\u0430\u0441\u0441 \u043e\u0440\u0443\u0436\u0438\u044f weaponlib \u0438 \u043d\u0430\u0437\u0432\u0430\u043d\u0438\u0435 \u0432 ID. */
    private static boolean isPistol(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getRegistryName() == null) return false;
        boolean gun = false;
        for (Class<?> c = stack.getItem().getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().endsWith(".weaponlib.Weapon")) gun = true;
        }
        if (!gun) return false;
        String path = stack.getItem().getRegistryName().getResourcePath();
        for (String name : PISTOLS) {
            if (path.contains(name) || path.equals("m9")) return true;
        }
        return false;
    }

    @SubscribeEvent
    public void drops(PlayerDropsEvent event) {
        if (running) event.setCanceled(true);
    }

    /** \u041c\u0438\u0440 \u0437\u0430\u043a\u0440\u044b\u0442: \u0437\u0430\u0431\u044b\u0432\u0430\u0435\u043c \u0432\u0441\u0451, \u0447\u0442\u043e \u043a \u043d\u0435\u043c\u0443 \u043e\u0442\u043d\u043e\u0441\u0438\u043b\u043e\u0441\u044c. */
    void forget() {
        running = false;
        inventories.clear();
        modes.clear();
        maniacPoint = survivorPoint = exitFirst = areaFirst = null;
    }

    /** \u041f\u0430\u0434\u0435\u043d\u0438\u0435 \u0441 4 \u0431\u043b\u043e\u043a\u043e\u0432 \u0438 \u0432\u044b\u0448\u0435 \u043e\u0433\u043b\u0443\u0448\u0430\u0435\u0442 \u0438 \u043c\u0430\u043d\u044c\u044f\u043a\u0430, \u0438 \u0432\u044b\u0436\u0438\u0432\u0448\u0438\u0445. */
    @SubscribeEvent
    public void fall(LivingFallEvent event) {
        if (!running || event.getDistance() < 4F || !(event.getEntityLiving() instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.getEntityLiving();
        UUID id = p.getUniqueID();
        if (dead.contains(id) || !(id.equals(maniac) || survivors.contains(id))) return;

        effect(p, MobEffects.SLOWNESS, STUN_SECONDS, 255); // \u043d\u0435 \u043c\u043e\u0436\u0435\u0442 \u0438\u0434\u0442\u0438
        effect(p, MobEffects.JUMP_BOOST, STUN_SECONDS, 128); // \u0438 \u043f\u0440\u044b\u0433\u0430\u0442\u044c
        effect(p, MobEffects.WEAKNESS, STUN_SECONDS, 255); // \u0438 \u0431\u0438\u0442\u044c
        effect(p, MobEffects.NAUSEA, STUN_SECONDS + 2, 0); // \u0433\u043e\u043b\u043e\u0432\u0430 \u043a\u0440\u0443\u0436\u0438\u0442\u0441\u044f
        stunned.put(id, ticks + STUN_SECONDS * 20);
        p.sendStatusMessage(new TextComponentString(TextFormatting.RED + "\u0422\u044b \u043e\u0433\u043b\u0443\u0448\u0451\u043d!"), true);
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
        int damage = Zones.get(p.getServer().getWorld(0)).swordDamage;
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Unbreakable", true);
        sword.setTagCompound(tag);
        sword.addAttributeModifier(SharedMonsterAttributes.ATTACK_DAMAGE.getName(),
                new AttributeModifier(UUID.fromString("5a1d0c3e-7d1b-4a57-9c2e-2b6f4f0b9a11"), "maniac damage",
                        damage - 1, 0), EntityEquipmentSlot.MAINHAND);
        sword.addAttributeModifier(SharedMonsterAttributes.ATTACK_SPEED.getName(),
                new AttributeModifier(UUID.fromString("9e2b7a44-1f0c-4d6a-8b3d-5c7e9a2f6d22"), "maniac speed",
                        -2.4, 0), EntityEquipmentSlot.MAINHAND);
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
