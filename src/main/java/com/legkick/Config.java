package com.legkick;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.HashMap;
import java.util.Map;

public class Config {
    public static final ForgeConfigSpec COMMON_SPEC, CLIENT_SPEC;
    /** значения по умолчанию для кнопки «Сброс» */
    private static final Map<Object, Object> DEFAULTS = new HashMap<>();

    // игра
    public static final ForgeConfigSpec.DoubleValue DAMAGE, KNOCKBACK, LIFT, RANGE, HIT_WIDTH, SPRINT_MULT, AIR_MULT, HUNGER;
    public static final ForgeConfigSpec.IntValue COOLDOWN, HIT_DELAY, TARGETS, IRON_HITS, REPAIR_SECONDS;
    public static final ForgeConfigSpec.BooleanValue CLOSE_DOORS, DOUBLE_DOORS, IRON_DESTROY, DOORS, TRAPDOORS, GATES, IRON, CRACK_TOP;
    // звуки
    public static final ForgeConfigSpec.ConfigValue<String> SND_MISS, SND_HIT, SND_WOOD, SND_IRON, SND_IRON_BREAK, SND_IRON_CLOSE;
    public static final ForgeConfigSpec.DoubleValue VOL_MISS, VOL_HIT, VOL_WOOD, VOL_IRON, VOL_IRON_BREAK, VOL_IRON_CLOSE;
    public static final ForgeConfigSpec.DoubleValue PIT_MISS, PIT_HIT, PIT_WOOD, PIT_IRON, PIT_IRON_BREAK, PIT_IRON_CLOSE;
    // внешний вид
    public static final ForgeConfigSpec.DoubleValue FP_X, FP_Y, FP_Z, FP_ANGLE, FP_YAW, FP_ROLL, FP_SCALE, FP_SWING,
            TP_ANGLE, TP_WINDUP, TP_SIDE, TP_SCALE, LEG_LENGTH, SHAKE, LOWER, DOWN_PITCH;
    public static final ForgeConfigSpec.IntValue DURATION, HIDE_DOWN;
    public static final ForgeConfigSpec.BooleanValue HIDE_HANDS, ARMOR, FP_LEG, FP_BOB, TP_STAND, COOLDOWN_BAR, PAUSE_BUTTON, PACK_OFF;

    private static ForgeConfigSpec.DoubleValue num(ForgeConfigSpec.Builder b, String name, double def, double min, double max) {
        ForgeConfigSpec.DoubleValue v = b.defineInRange(name, def, min, max);
        DEFAULTS.put(v, def);
        return v;
    }

    private static ForgeConfigSpec.IntValue whole(ForgeConfigSpec.Builder b, String name, int def, int min, int max) {
        ForgeConfigSpec.IntValue v = b.defineInRange(name, def, min, max);
        DEFAULTS.put(v, def);
        return v;
    }

    private static ForgeConfigSpec.BooleanValue flag(ForgeConfigSpec.Builder b, String name, boolean def) {
        ForgeConfigSpec.BooleanValue v = b.define(name, def);
        DEFAULTS.put(v, def);
        return v;
    }

    private static ForgeConfigSpec.ConfigValue<String> text(ForgeConfigSpec.Builder b, String name, String def) {
        ForgeConfigSpec.ConfigValue<String> v = b.define(name, def);
        DEFAULTS.put(v, def);
        return v;
    }

    @SuppressWarnings("unchecked")
    public static <T> void reset(ForgeConfigSpec.ConfigValue<T> value) {
        value.set((T) DEFAULTS.get(value));
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DAMAGE = num(b, "damage", 3.0, 0, 100);
        KNOCKBACK = num(b, "knockback", 1.8, 0, 8);
        LIFT = num(b, "lift", 0.45, 0, 2);
        RANGE = num(b, "range", 2.8, 1, 6);
        HIT_WIDTH = num(b, "hitWidth", 0.4, 0, 1.5);
        SPRINT_MULT = num(b, "sprintMultiplier", 1.3, 1, 3);
        AIR_MULT = num(b, "airDamageMultiplier", 1.5, 1, 3);
        HUNGER = num(b, "hunger", 0.1, 0, 4);
        COOLDOWN = whole(b, "cooldownTicks", 20, 0, 200);
        HIT_DELAY = whole(b, "hitDelayTicks", 4, 1, 20);
        TARGETS = whole(b, "maxTargets", 1, 1, 10);
        IRON_HITS = whole(b, "ironDoorHits", 3, 2, 5);
        REPAIR_SECONDS = whole(b, "repairSeconds", 60, 0, 600);
        CLOSE_DOORS = flag(b, "kickClosesOpenDoors", true);
        DOUBLE_DOORS = flag(b, "kickBothDoors", false);
        IRON_DESTROY = flag(b, "ironDoorDestroy", false);
        DOORS = flag(b, "kickDoors", true);
        TRAPDOORS = flag(b, "kickTrapdoors", true);
        GATES = flag(b, "kickFenceGates", true);
        IRON = flag(b, "damageIron", true);
        CRACK_TOP = flag(b, "crackOnlyTopHalf", true);

        SND_MISS = text(b, "soundMiss", "minecraft:entity.player.attack.sweep");
        SND_HIT = text(b, "soundHit", "minecraft:entity.player.attack.knockback");
        SND_WOOD = text(b, "soundWoodDoor", "minecraft:entity.zombie.break_wooden_door");
        SND_IRON = text(b, "soundIronDamage", "minecraft:block.anvil.land");
        SND_IRON_BREAK = text(b, "soundIronBreak", "minecraft:entity.zombie.attack_iron_door");
        SND_IRON_CLOSE = text(b, "soundIronClose", "minecraft:block.iron_door.close");
        VOL_IRON_CLOSE = num(b, "volumeIronClose", 1, 0, 2);
        PIT_IRON_CLOSE = num(b, "pitchIronClose", 1, 0.5, 2);
        VOL_MISS = num(b, "volumeMiss", 0.8, 0, 2);
        VOL_HIT = num(b, "volumeHit", 1, 0, 2);
        VOL_WOOD = num(b, "volumeWoodDoor", 1, 0, 2);
        VOL_IRON = num(b, "volumeIronDamage", 1, 0, 2);
        VOL_IRON_BREAK = num(b, "volumeIronBreak", 1, 0, 2);
        PIT_MISS = num(b, "pitchMiss", 1, 0.5, 2);
        PIT_HIT = num(b, "pitchHit", 1, 0.5, 2);
        PIT_WOOD = num(b, "pitchWoodDoor", 1, 0.5, 2);
        PIT_IRON = num(b, "pitchIronDamage", 1, 0.5, 2);
        PIT_IRON_BREAK = num(b, "pitchIronBreak", 1, 0.5, 2);
        COMMON_SPEC = b.build();

        ForgeConfigSpec.Builder c = new ForgeConfigSpec.Builder();
        FP_X = num(c, "fpOffsetX", 0, -1, 1);
        FP_Y = num(c, "fpOffsetY", 0, -1, 1);
        FP_Z = num(c, "fpOffsetZ", 0.1, -1, 1);
        FP_ANGLE = num(c, "fpAngle", 0, -60, 60);
        FP_YAW = num(c, "fpYaw", 0, -45, 45);
        FP_ROLL = num(c, "fpRoll", 0, -45, 45);
        FP_SCALE = num(c, "fpScale", 1.08, 0.4, 2.5);
        FP_SWING = num(c, "fpSwing", 1, 0.2, 2);
        TP_ANGLE = num(c, "tpKickAngle", 90, 30, 150);
        TP_WINDUP = num(c, "tpWindupAngle", 30, 0, 90);
        TP_SIDE = num(c, "tpSideAngle", 8, -30, 30);
        TP_SCALE = num(c, "tpScale", 1, 0.5, 2);
        SHAKE = num(c, "cameraShake", 2.5, 0, 8);
        LOWER = num(c, "handsLowerAmount", 0.9, 0.2, 2);
        DOWN_PITCH = num(c, "lookDownPitch", 30, 0, 85);
        DURATION = whole(c, "animationTicks", 13, 6, 30);
        HIDE_DOWN = whole(c, "hideLegWhenLookingDown", 0, 0, 2); // 0 авто, 1 всегда, 2 никогда
        HIDE_HANDS = flag(c, "lowerHandsWhileKicking", true);
        ARMOR = flag(c, "showArmorOnLeg", false);
        FP_LEG = flag(c, "showFirstPersonLeg", true);
        FP_BOB = flag(c, "legBobsWhenWalking", false);
        TP_STAND = flag(c, "stopOtherLegWhenWalking", true);
        COOLDOWN_BAR = flag(c, "cooldownBar", true);
        PAUSE_BUTTON = flag(c, "pauseMenuButton", true);
        LEG_LENGTH = num(c, "legLength", 1, 0.5, 2);
        PACK_OFF = flag(c, "vanillaModelDuringKick", true);
        CLIENT_SPEC = c.build();
    }
}
