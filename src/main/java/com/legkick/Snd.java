package com.legkick;

/** все звуки мода: ключ в конфиге, звук по умолчанию, категория в меню, подписи */
public enum Snd {
    MISS("Miss", "minecraft:entity.player.attack.sweep", 0, "Мимо", "Miss", 0.8),
    HIT("Hit", "minecraft:entity.player.attack.knockback", 0, "Попал по мобу", "Mob hit", 1),
    DOOR_OPEN("WoodDoor", "minecraft:entity.zombie.break_wooden_door", 1, "Открытие", "Open", 1),
    DOOR_CLOSE("WoodDoorClose", "minecraft:entity.zombie.break_wooden_door", 1, "Закрытие", "Close", 1),
    IRON_HIT("IronDamage", "minecraft:block.anvil.land", 2, "Удар по двери", "Hit", 1),
    IRON_OPEN("IronBreak", "minecraft:entity.zombie.attack_iron_door", 2, "Открытие (выбита)", "Open (burst)", 1),
    IRON_CLOSE("IronClose", "minecraft:entity.zombie.attack_iron_door", 2, "Закрытие", "Close", 1),
    TRAP_OPEN("TrapOpen", "minecraft:entity.zombie.break_wooden_door", 3, "Открытие", "Open", 1),
    TRAP_CLOSE("TrapClose", "minecraft:entity.zombie.break_wooden_door", 3, "Закрытие", "Close", 1),
    ITRAP_HIT("IronTrapHit", "minecraft:block.anvil.land", 4, "Удар по люку", "Hit", 1),
    ITRAP_OPEN("IronTrapOpen", "minecraft:entity.zombie.attack_iron_door", 4, "Открытие (выбит)", "Open (burst)", 1),
    ITRAP_CLOSE("IronTrapClose", "minecraft:entity.zombie.attack_iron_door", 4, "Закрытие", "Close", 1),
    GATE_OPEN("GateOpen", "minecraft:entity.zombie.break_wooden_door", 5, "Открытие", "Open", 1),
    GATE_CLOSE("GateClose", "minecraft:entity.zombie.break_wooden_door", 5, "Закрытие", "Close", 1);

    public final String key, def, ru, en;
    public final int group;
    public final double volume;

    Snd(String key, String def, int group, String ru, String en, double volume) {
        this.key = key;
        this.def = def;
        this.group = group;
        this.ru = ru;
        this.en = en;
        this.volume = volume;
    }
}
