package com.legkick;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class SettingsScreen extends Screen {
    private static final String[][] CHOICES = {
            {"Зомби ломает дверь", "Zombie breaks door", "minecraft:entity.zombie.break_wooden_door"},
            {"Зомби стучит в дерево", "Zombie bangs wood", "minecraft:entity.zombie.attack_wooden_door"},
            {"Зомби бьёт по железу", "Zombie bangs iron", "minecraft:entity.zombie.attack_iron_door"},
            {"Свой: удар по дереву", "Mod: wood kick", "legkick:kick_wood"},
            {"Свой: дверь выбита", "Mod: door burst", "legkick:door_burst"},
            {"Свой: треск досок", "Mod: wood crack", "legkick:wood_crack"},
            {"Свой: удар по железу", "Mod: metal bang", "legkick:metal_bang"},
            {"Свой: железо выбито", "Mod: metal burst", "legkick:metal_burst"},
            {"Дверь: открытие", "Door open", "minecraft:block.wooden_door.open"},
            {"Дверь: закрытие", "Door close", "minecraft:block.wooden_door.close"},
            {"Люк: открытие", "Trapdoor open", "minecraft:block.wooden_trapdoor.open"},
            {"Люк: закрытие", "Trapdoor close", "minecraft:block.wooden_trapdoor.close"},
            {"Калитка: открытие", "Gate open", "minecraft:block.fence_gate.open"},
            {"Калитка: закрытие", "Gate close", "minecraft:block.fence_gate.close"},
            {"Жел. дверь: открытие", "Iron door open", "minecraft:block.iron_door.open"},
            {"Жел. дверь: закрытие", "Iron door close", "minecraft:block.iron_door.close"},
            {"Жел. люк: открытие", "Iron trapdoor open", "minecraft:block.iron_trapdoor.open"},
            {"Жел. люк: закрытие", "Iron trapdoor close", "minecraft:block.iron_trapdoor.close"},
            {"Дерево сломано", "Wood broken", "minecraft:block.wood.break"},
            {"Наковальня: износ", "Anvil use", "minecraft:block.anvil.use"},
            {"Наковальня: удар", "Anvil land", "minecraft:block.anvil.land"},
            {"Наковальня: разбита", "Anvil destroyed", "minecraft:block.anvil.destroy"},
            {"Щит: блок", "Shield block", "minecraft:item.shield.block"},
            {"Щит: сломан", "Shield break", "minecraft:item.shield.break"},
            {"Отбрасывание", "Knockback", "minecraft:entity.player.attack.knockback"},
            {"Сильный удар", "Strong hit", "minecraft:entity.player.attack.strong"},
            {"Крит", "Crit", "minecraft:entity.player.attack.crit"},
            {"Взмах", "Sweep", "minecraft:entity.player.attack.sweep"},
            {"Слабый удар", "Weak hit", "minecraft:entity.player.attack.nodamage"},
            {"Железный голем", "Iron golem", "minecraft:entity.iron_golem.attack"},
            {"Разоритель", "Ravager", "minecraft:entity.ravager.attack"},
            {"Взрыв", "Explosion", "minecraft:entity.generic.explode"},
    };
    private int group;
    private final List<String> labels = new ArrayList<>();
    private final List<Integer> labelY = new ArrayList<>();

    private final Screen parent;
    private int tab;
    private int row;
    private final List<Runnable> resets = new ArrayList<>();

    public SettingsScreen(Screen parent) {
        super(Component.literal(Lang.t("Удар ногой", "Leg Kick")));
        this.parent = parent;
    }

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
    }

    public boolean previewLeg() {
        return tab <= 1;
    }

    private static String t(String ru, String en) {
        return Lang.t(ru, en);
    }

    @Override
    protected void init() {
        String[] tabs = {t("1 лицо", "1st"), t("3 лицо", "3rd"), t("Удар", "Kick"), t("Ещё", "More"),
                t("Двери", "Doors"), t("Звуки", "Sounds"), t("Моды", "Compat")};
        int tw = Math.min(80, (width - 6) / tabs.length);
        for (int i = 0; i < tabs.length; i++) {
            int n = i;
            Button button = Button.builder(Component.literal(tabs[i]), x -> { tab = n; rebuildWidgets(); })
                    .bounds(width / 2 - tw * tabs.length / 2 + i * tw, 17, tw - 1, 20).build();
            button.active = tab != i;
            addRenderableWidget(button);
        }
        row = 0;
        resets.clear();
        labels.clear();
        labelY.clear();
        if (tab == 0) {
            number(0, t("Влево/вправо", "Left/right"), Config.FP_X, -1, 1, 0.02);
            number(0, t("Вниз/вверх", "Down/up"), Config.FP_Y, -1, 1, 0.02);
            number(0, t("Дальше/ближе", "Depth"), Config.FP_Z, -1, 1, 0.02);
            number(0, t("Наклон", "Pitch"), Config.FP_ANGLE, -60, 60, 1);
            number(0, t("Поворот", "Yaw"), Config.FP_YAW, -45, 45, 1);
            number(0, t("Крен", "Roll"), Config.FP_ROLL, -45, 45, 1);
            number(0, t("Размер", "Size"), Config.FP_SCALE, 0.4, 2.5, 0.02);
            number(0, t("Размах", "Swing"), Config.FP_SWING, 0.2, 2, 0.05);
            row = 0;
            number(1, t("Длина ноги", "Leg length"), Config.LEG_LENGTH, 0.5, 2, 0.05);
            toggle(1, t("Нога в 1 лице", "1st person leg"), Config.FP_LEG);
            toggle(1, t("Качать при ходьбе", "Walk bobbing"), Config.FP_BOB);
            toggle(1, t("Убирать руки", "Lower hands"), Config.HIDE_HANDS);
            number(1, t("Руки вниз на", "Lower by"), Config.LOWER, 0.2, 2, 0.1);
            toggle(1, t("Броня на ноге", "Armor on leg"), Config.ARMOR);
            number(1, t("Тряска камеры", "Camera shake"), Config.SHAKE, 0, 8, 0.5);
        } else if (tab == 1) {
            number(0, t("Размах удара", "Kick angle"), Config.TP_ANGLE, 30, 150, 1);
            number(0, t("Замах назад", "Wind-up"), Config.TP_WINDUP, 0, 90, 1);
            number(0, t("В сторону", "Side angle"), Config.TP_SIDE, -30, 30, 1);
            number(0, t("Размер ноги", "Leg size"), Config.TP_SCALE, 0.5, 2, 0.05);
            row = 0;
            integer(1, t("Анимация, тики", "Duration, ticks"), Config.DURATION, 6, 30);
            toggle(1, t("Опорная стоит", "Freeze other leg"), Config.TP_STAND);
        } else if (tab == 2) {
            number(0, t("Урон (2=сердце)", "Damage (2=heart)"), Config.DAMAGE, 0, 100, 0.5);
            number(0, t("Длина удара", "Reach"), Config.RANGE, 1, 6, 0.1);
            number(0, t("Ширина удара", "Hit width"), Config.HIT_WIDTH, 0, 1.5, 0.05);
            integer(0, t("Целей за удар", "Max targets"), Config.TARGETS, 1, 10);
            integer(0, t("Кулдаун (20=1с)", "Cooldown (20=1s)"), Config.COOLDOWN, 0, 200);
            integer(0, t("Задержка урона", "Hit delay"), Config.HIT_DELAY, 1, 20);
            row = 0;
            number(1, t("Отталкивание", "Knockback"), Config.KNOCKBACK, 0, 8, 0.1);
            number(1, t("Подброс", "Lift"), Config.LIFT, 0, 2, 0.05);
            number(1, t("Сила на бегу x", "Sprint power x"), Config.SPRINT_MULT, 1, 3, 0.1);
            number(1, t("Урон в прыжке x", "Air damage x"), Config.AIR_MULT, 1, 3, 0.1);
            integer(1, t("Замедление мобу, с", "Stun, sec"), Config.STUN_SECONDS, 0, 10);
            number(1, t("Расход сытости", "Hunger cost"), Config.HUNGER, 0, 4, 0.1);
        } else if (tab == 3) {
            toggle(0, t("Бить игроков", "Kick players"), Config.KICK_PLAYERS);
            toggle(0, t("В приседе", "While crouching"), Config.CROUCH);
            toggle(0, t("В воздухе", "In air"), Config.IN_AIR);
            toggle(0, t("В воде", "In water"), Config.IN_WATER);
            number(0, t("Замедление себя", "Self slowdown"), Config.SLOWDOWN, 0, 1, 0.1);
            row = 0;
            number(1, t("Урон от ботинок", "Boot damage"), Config.BOOT_BONUS, 0, 3, 0.1);
            integer(1, t("Износ ботинок", "Boot wear"), Config.BOOT_WEAR, 0, 10);
            toggle(1, t("Частицы", "Particles"), Config.PARTICLES);
            toggle(1, t("Выбивать стекло", "Break glass"), Config.GLASS);
            toggle(1, t("Полоска КД", "Cooldown bar"), Config.COOLDOWN_BAR);
            toggle(1, t("Кнопка в паузе", "Pause button"), Config.PAUSE_BUTTON);
        } else if (tab == 4) {
            toggle(0, t("Двери", "Doors"), Config.DOORS);
            toggle(0, t("Люки", "Trapdoors"), Config.TRAPDOORS);
            toggle(0, t("Калитки", "Fence gates"), Config.GATES);
            toggle(0, t("Закрывать ударом", "Kick to close"), Config.CLOSE_DOORS);
            toggle(0, t("Двойные двери", "Double doors"), Config.DOUBLE_DOORS);
            toggle(0, t("Двойные железные", "Double iron"), Config.DOUBLE_IRON);
            row = 0;
            toggle(1, t("Ломать железо", "Break iron"), Config.IRON);
            integer(1, t("Ударов: одна", "Hits: single"), Config.IRON_HITS, 2, 5);
            integer(1, t("Ударов: двойная", "Hits: double"), Config.DOUBLE_IRON_HITS, 2, 10);
            toggle(1, t("Уничтожать дверь", "Destroy door"), Config.IRON_DESTROY);
            toggle(1, t("Трещины сверху", "Cracks on top"), Config.CRACK_TOP);
            integer(1, t("Починка, сек", "Repair, sec"), Config.REPAIR_SECONDS, 0, 600);
        } else if (tab == 5) {
            soundTab();
        } else {
            cycle(0, t("Нога внизу прятать", "Hide leg looking down"), Config.HIDE_DOWN,
                    new String[]{t("авто", "auto"), t("да", "yes"), t("нет", "no")});
            number(0, t("Угол взгляда", "Look-down angle"), Config.DOWN_PITCH, 0, 85, 1);
            toggle(0, t("Нога тела (FPM)", "Body leg (FPM)"), Config.BODY_LEG);
            toggle(0, t("Пак выкл. в ударе", "Pack off in kick"), Config.PACK_OFF);
        }
        addRenderableWidget(Button.builder(Component.literal(t("Сброс вкладки", "Reset tab")), x -> {
            resets.forEach(Runnable::run);
            rebuildWidgets();
        }).bounds(width / 2 - 102, height - 23, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal(t("Готово", "Done")), x -> onClose())
                .bounds(width / 2 + 2, height - 23, 100, 20).build());
    }

    private void soundTab() {
        String[] groups = {t("Мобы", "Mobs"), t("Двери", "Doors"), t("Жел.двери", "Iron doors"),
                t("Люки", "Traps"), t("Жел.люки", "Iron traps"), t("Калитки", "Gates")};
        for (int i = 0; i < groups.length; i++) {
            int n = i;
            Button button = Button.builder(Component.literal(groups[i]), x -> { group = n; rebuildWidgets(); })
                    .bounds(width / 2 - 159 + i * 53, 40, 52, 18).build();
            button.active = group != i;
            addRenderableWidget(button);
        }
        int y = 62;
        for (Snd snd : Snd.values()) {
            if (snd.group != group) continue;
            soundRow(y, t(snd.ru, snd.en), Config.SOUNDS.get(snd));
            y += 34;
        }
    }

    private void soundRow(int y, String name, Config.Sound c) {
        resets.add(() -> { Config.reset(c.id()); Config.reset(c.volume()); Config.reset(c.pitch()); });
        labels.add(name);
        labelY.add(y);
        int left = width / 2 - 168;
        int index = -1;
        for (int i = 0; i < CHOICES.length; i++) {
            if (CHOICES[i][2].equals(c.id().get())) index = i;
        }
        int next = (index + 1) % CHOICES.length;
        int prev = index <= 0 ? CHOICES.length - 1 : index - 1;
        String label = index < 0 ? c.id().get() : t(CHOICES[index][0], CHOICES[index][1]);
        small(left, y + 10, 18, "<", () -> { c.id().set(CHOICES[prev][2]); rebuildWidgets(); });
        small(left + 20, y + 10, 170, label, () -> { c.id().set(CHOICES[next][2]); rebuildWidgets(); });
        small(left + 192, y + 10, 18, ">", () -> { c.id().set(CHOICES[next][2]); rebuildWidgets(); });
        slider(left + 212, y + 10, 50, t("Гр", "Vol"), c.volume().get(), 0, 2, 0.1, v -> c.volume().set(v));
        slider(left + 264, y + 10, 50, t("Тон", "Pt"), c.pitch().get(), 0.5, 2, 0.1, v -> c.pitch().set(v));
        small(left + 316, y + 10, 20, "▶", () -> {
            ResourceLocation rl = ResourceLocation.tryParse(c.id().get());
            if (rl != null) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                    SoundEvent.createVariableRangeEvent(rl), c.pitch().get().floatValue(), c.volume().get().floatValue()));
        });
    }

    private void small(int x, int y, int w, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private int colX(int col) {
        // на вкладках анимации настройки по краям, чтобы видеть ногу
        if (tab <= 1) return col == 0 ? 5 : width - 135;
        return width / 2 + (col == 0 ? -155 : 5);
    }

    private int colW() {
        return tab <= 1 ? 130 : 150;
    }

    private int nextY() {
        return 40 + row++ * 21;
    }

    private void number(int col, String name, ForgeConfigSpec.DoubleValue value, double min, double max, double step) {
        resets.add(() -> Config.reset(value));
        slider(colX(col), nextY(), colW(), name, value.get(), min, max, step, v -> value.set(v));
    }

    private void integer(int col, String name, ForgeConfigSpec.IntValue value, int min, int max) {
        resets.add(() -> Config.reset(value));
        slider(colX(col), nextY(), colW(), name, value.get(), min, max, 1, v -> value.set((int) Math.round(v)));
    }

    private void cycle(int col, String name, ForgeConfigSpec.IntValue value, String[] labels) {
        resets.add(() -> Config.reset(value));
        addRenderableWidget(Button.builder(Component.literal(name + ": " + labels[value.get()]), x -> {
            value.set((value.get() + 1) % labels.length);
            rebuildWidgets();
        }).bounds(colX(col), nextY(), colW(), 20).build());
    }

    private void slider(int x, int y, int w, String name, double start, double min, double max, double step, Consumer<Double> save) {
        AbstractSliderButton s = new AbstractSliderButton(x, y, w, 20, Component.empty(), Mth.clamp((start - min) / (max - min), 0, 1)) {
            { updateMessage(); }

            private double real() {
                double v = Math.round((min + value * (max - min)) / step) * step;
                return Mth.clamp(Math.round(v * 100) / 100.0, min, max);
            }

            @Override
            protected void updateMessage() {
                double v = real();
                String text = step >= 1 ? String.valueOf((int) v) : String.valueOf(v);
                setMessage(Component.literal(name + ": " + text));
            }

            @Override
            protected void applyValue() {
                save.accept(real());
            }
        };
        addRenderableWidget(s);
    }

    private void toggle(int col, String name, ForgeConfigSpec.BooleanValue value) {
        resets.add(() -> Config.reset(value));
        addRenderableWidget(Button.builder(Component.literal(name + ": " + (value.get() ? t("да", "yes") : t("нет", "no"))), x -> {
            value.set(!value.get());
            rebuildWidgets();
        }).bounds(colX(col), nextY(), colW(), 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (tab > 1) renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 6, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partial);
        for (int i = 0; i < labels.size(); i++) {
            g.drawCenteredString(font, labels.get(i), width / 2, labelY.get(i), 0xFFDD88);
        }
    }

    @Override
    public void onClose() {
        Config.COMMON_SPEC.save();
        Config.CLIENT_SPEC.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        Config.COMMON_SPEC.save();
        Config.CLIENT_SPEC.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
