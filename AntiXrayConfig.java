package com.omar.antixray;

import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.config.Configuration;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class AntiXrayConfig {
    public static boolean enabled;
    public static int maxY;
    public static int maxBlocksPerChunk;
    public static boolean hideOnlyBuried;
    public static Set<String> blockNames = Collections.emptySet();

    private AntiXrayConfig() {}

    public static void load(File configDir) {
        Configuration cfg = new Configuration(new File(configDir, "omarantixray.cfg"));
        enabled = cfg.getBoolean("enabled", "general", true,
                "Master switch.");
        maxY = cfg.getInt("maxY", "general", 32, 1, 255,
                "Only hide configured ores at or below this Y level.");
        maxBlocksPerChunk = cfg.getInt("maxBlocksPerChunk", "general", 512, 0, 4096,
                "Safety limit. 0 means unlimited.");
        hideOnlyBuried = cfg.getBoolean("hideOnlyBuried", "general", true,
                "Do not hide ores that touch air.");
        String[] defaults = {
                "minecraft:diamond_ore",
                "minecraft:gold_ore",
                "minecraft:iron_ore",
                "minecraft:coal_ore",
                "minecraft:lapis_ore",
                "minecraft:redstone_ore",
                "minecraft:lit_redstone_ore",
                "minecraft:emerald_ore",
                "minecraft:quartz_ore"
        };
        String[] names = cfg.getStringList("blocks", "general", defaults,
                "Block registry names to hide. Example: othermod:ore_copper");
        Set<String> parsed = new HashSet<String>();
        for (String name : names) {
            if (name != null && name.trim().length() > 0) {
                ResourceLocation id = new ResourceLocation(name.trim());
                parsed.add(id.toString());
            }
        }
        blockNames = parsed;
        if (cfg.hasChanged()) cfg.save();
    }

    public static boolean isTarget(Block block) {
        ResourceLocation id = Block.REGISTRY.getNameForObject(block);
        return id != null && blockNames.contains(id.toString());
    }
}
