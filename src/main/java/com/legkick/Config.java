package com.legkick;

import net.minecraftforge.common.ForgeConfigSpec;

public class Config {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    // игра (действует на сервере / в одиночной игре)
    public static final ForgeConfigSpec.DoubleValue DAMAGE, KNOCKBACK, LIFT, RANGE;
    public static final ForgeConfigSpec.IntValue COOLDOWN, IRON_HITS, REPAIR_SECONDS;
    public static final ForgeConfigSpec.BooleanValue CLOSE_DOORS, DOUBLE_DOORS, IRON_DESTROY;
    // звуки
    public static final ForgeConfigSpec.ConfigValue<String> SND_MISS, SND_HIT, SND_WOOD, SND_IRON, SND_IRON_BREAK;
    public static final ForgeConfigSpec.DoubleValue VOL_MISS, VOL_HIT, VOL_WOOD, VOL_IRON, VOL_IRON_BREAK;
    // внешний вид (только у тебя)
    public static final ForgeConfigSpec.DoubleValue LEG_X, LEG_Y, LEG_Z, LEG_ANGLE, LEG_YAW, LEG_SCALE, TP_ANGLE, TP_SCALE, SHAKE;
    public static final ForgeConfigSpec.IntValue DURATION;
    public static final ForgeConfigSpec.BooleanValue HIDE_HANDS, ARMOR;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DAMAGE = b.defineInRange("damage", 3.0, 0.0, 40.0);
        KNOCKBACK = b.defineInRange("knockback", 1.8, 0.0, 5.0);
        LIFT = b.defineInRange("lift", 0.45, 0.0, 1.5);
        RANGE = b.defineInRange("range", 2.8, 1.0, 5.0);
        COOLDOWN = b.defineInRange("cooldownTicks", 20, 0, 100);
        IRON_HITS = b.defineInRange("ironDoorHits", 3, 2, 5);
        REPAIR_SECONDS = b.comment("0 = трещины не исчезают").defineInRange("repairSeconds", 60, 0, 600);
        CLOSE_DOORS = b.define("kickClosesOpenDoors", true);
        DOUBLE_DOORS = b.define("openDoubleDoors", true);
        IRON_DESTROY = b.comment("true = после последнего удара дверь ломается и выпадает").define("ironDoorDestroy", false);

        SND_MISS = b.define("soundMiss", "minecraft:entity.player.attack.sweep");
        SND_HIT = b.define("soundHit", "minecraft:entity.player.attack.knockback");
        SND_WOOD = b.define("soundWoodDoor", "minecraft:entity.zombie.break_wooden_door");
        SND_IRON = b.define("soundIronDamage", "minecraft:block.anvil.use");
        SND_IRON_BREAK = b.define("soundIronBreak", "minecraft:block.anvil.destroy");
        VOL_MISS = b.defineInRange("volumeMiss", 0.8, 0.0, 2.0);
        VOL_HIT = b.defineInRange("volumeHit", 1.0, 0.0, 2.0);
        VOL_WOOD = b.defineInRange("volumeWoodDoor", 1.0, 0.0, 2.0);
        VOL_IRON = b.defineInRange("volumeIronDamage", 1.0, 0.0, 2.0);
        VOL_IRON_BREAK = b.defineInRange("volumeIronBreak", 1.0, 0.0, 2.0);
        COMMON_SPEC = b.build();

        ForgeConfigSpec.Builder c = new ForgeConfigSpec.Builder();
        LEG_X = c.defineInRange("legX", 0.14, -1.0, 1.0);
        LEG_Y = c.defineInRange("legY", -0.62, -1.5, 0.5);
        LEG_Z = c.defineInRange("legZ", -0.15, -1.0, 0.5);
        LEG_ANGLE = c.defineInRange("legAngle", 22.0, -20.0, 70.0);
        LEG_YAW = c.defineInRange("legYaw", 8.0, -45.0, 45.0);
        LEG_SCALE = c.defineInRange("legScale", 1.1, 0.4, 2.5);
        TP_ANGLE = c.defineInRange("thirdPersonAngle", 95.0, 40.0, 130.0);
        TP_SCALE = c.defineInRange("thirdPersonScale", 1.0, 0.5, 2.0);
        SHAKE = c.defineInRange("cameraShake", 2.0, 0.0, 8.0);
        DURATION = c.defineInRange("animationTicks", 11, 6, 30);
        HIDE_HANDS = c.define("lowerHandsWhileKicking", true);
        ARMOR = c.define("showArmorOnLeg", true);
        CLIENT_SPEC = c.build();
    }
}
