package com.example.maniac;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;

import java.util.ArrayList;
import java.util.List;

/** \u0417\u043e\u043d\u044b \u043f\u043e\u0431\u0435\u0433\u0430. \u0421\u043e\u0445\u0440\u0430\u043d\u044f\u044e\u0442\u0441\u044f \u0432\u043c\u0435\u0441\u0442\u0435 \u0441 \u043c\u0438\u0440\u043e\u043c. */
public class Zones extends WorldSavedData {
    private static final String NAME = "maniac_exits";
    private final List<int[]> boxes = new ArrayList<>();
    /** \u041d\u0438\u043a \u043c\u0430\u043d\u044c\u044f\u043a\u0430 \u0438 \u043e\u0431\u043b\u0430\u0441\u0442\u044c \u0441\u043b\u0443\u0447\u0430\u0439\u043d\u043e\u0433\u043e \u043f\u043e\u044f\u0432\u043b\u0435\u043d\u0438\u044f \u0432\u044b\u0436\u0438\u0432\u0448\u0438\u0445 (\u043f\u0443\u0441\u0442\u043e\u0439 \u043c\u0430\u0441\u0441\u0438\u0432, \u0435\u0441\u043b\u0438 \u043d\u0435 \u0437\u0430\u0434\u0430\u043d\u0430). */
    String maniacName = "";
    int[] area = new int[0];
    /** \u0423\u0440\u043e\u043d \u0436\u0435\u043b\u0435\u0437\u043d\u043e\u0433\u043e \u043c\u0435\u0447\u0430 \u043c\u0430\u043d\u044c\u044f\u043a\u0430 (2 = \u043e\u0434\u043d\u043e \u0441\u0435\u0440\u0434\u0446\u0435). */
    int swordDamage = 10;

    public Zones(String name) {
        super(name);
    }

    static Zones get(World world) {
        Zones zones = (Zones) world.getMapStorage().getOrLoadData(Zones.class, NAME);
        if (zones == null) {
            zones = new Zones(NAME);
            world.getMapStorage().setData(NAME, zones);
        }
        return zones;
    }

    void add(BlockPos a, BlockPos b) {
        boxes.add(new int[] {
                Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ())});
        markDirty();
    }

    void clear() {
        boxes.clear();
        markDirty();
    }

    int count() {
        return boxes.size();
    }

    boolean touches(AxisAlignedBB player) {
        for (int[] z : boxes) {
            if (new AxisAlignedBB(z[0], z[1], z[2], z[3] + 1, z[4] + 1, z[5] + 1).intersects(player)) return true;
        }
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        boxes.clear();
        maniacName = tag.getString("maniac");
        area = tag.getIntArray("area");
        swordDamage = tag.hasKey("sword") ? tag.getInteger("sword") : 10;
        NBTTagList list = tag.getTagList("zones", 11);
        for (int i = 0; i < list.tagCount(); i++) boxes.add(list.getIntArrayAt(i));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (int[] z : boxes) list.appendTag(new NBTTagIntArray(z));
        tag.setTag("zones", list);
        tag.setString("maniac", maniacName);
        tag.setIntArray("area", area);
        tag.setInteger("sword", swordDamage);
        return tag;
    }
}
