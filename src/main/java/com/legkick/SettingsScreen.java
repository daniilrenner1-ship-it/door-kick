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
    private static final String[][] SOUNDS = {
            {"Зомби ломает дверь", "entity.zombie.break_wooden_door"},
            {"Зомби стучит в дверь", "entity.zombie.attack_wooden_door"},
            {"Зомби бьёт по железу", "entity.zombie.attack_iron_door"},
            {"Жел. дверь: закрытие", "block.iron_door.close"},
            {"Жел. люк: закрытие", "block.iron_trapdoor.close"},
            {"Жел. дверь: открытие", "block.iron_door.open"},
            {"Наковальня: износ", "block.anvil.use"},
            {"Наковальня: удар", "block.anvil.land"},
            {"Наковальня: разбита", "block.anvil.destroy"},
            {"Щит", "item.shield.block"},
            {"Отбрасывание", "entity.player.attack.knockback"},
            {"Сильный удар", "entity.player.attack.strong"},
            {"Крит", "entity.player.attack.crit"},
            {"Взмах", "entity.player.attack.sweep"},
            {"Мимо", "entity.player.attack.nodamage"},
            {"Железный голем", "entity.iron_golem.attack"},
    };

    private final Screen parent;
    private int tab;
    private int row;
    private final List<Runnable> resets = new ArrayList<>();

    public SettingsScreen(Screen parent) {
        super(Component.literal("Удар ногой"));
        this.parent = parent;
    }

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
    }

    public boolean previewLeg() {
        return tab <= 1;
    }

    @Override
    protected void init() {
        String[] tabs = {"1 лицо", "3 лицо", "Удар", "Двери", "Звуки"};
        int tw = Math.min(90, (width - 10) / tabs.length);
        for (int i = 0; i < tabs.length; i++) {
            int n = i;
            Button button = Button.builder(Component.literal(tabs[i]), x -> { tab = n; rebuildWidgets(); })
                    .bounds(width / 2 - tw * tabs.length / 2 + i * tw, 17, tw - 2, 20).build();
            button.active = tab != i;
            addRenderableWidget(button);
        }
        row = 0;
        resets.clear();
        if (tab == 0) {
            number(0, "Влево/вправо", Config.FP_X, -1, 1, 0.02);
            number(0, "Вниз/вверх", Config.FP_Y, -1, 1, 0.02);
            number(0, "Дальше/ближе", Config.FP_Z, -1, 1, 0.02);
            number(0, "Наклон", Config.FP_ANGLE, -60, 60, 1);
            number(0, "Поворот", Config.FP_YAW, -45, 45, 1);
            number(0, "Крен", Config.FP_ROLL, -45, 45, 1);
            number(0, "Размер", Config.FP_SCALE, 0.4, 2.5, 0.02);
            number(0, "Размах удара", Config.FP_SWING, 0.2, 2, 0.05);
            number(0, "Длина ноги", Config.LEG_LENGTH, 0.5, 2, 0.05);
            row = 0;
            toggle(1, "Нога в 1 лице", Config.FP_LEG);
            cycle(1, "Прятать внизу", Config.HIDE_DOWN, new String[]{"авто", "да", "нет"});
            number(1, "Угол взгляда", Config.DOWN_PITCH, 0, 85, 1);
            toggle(1, "Качать при ходьбе", Config.FP_BOB);
            toggle(1, "Убирать руки", Config.HIDE_HANDS);
            number(1, "Руки вниз на", Config.LOWER, 0.2, 2, 0.1);
            toggle(1, "Броня на ноге", Config.ARMOR);
            number(1, "Тряска камеры", Config.SHAKE, 0, 8, 0.5);
        } else if (tab == 1) {
            number(0, "Размах удара", Config.TP_ANGLE, 30, 150, 1);
            number(0, "Замах назад", Config.TP_WINDUP, 0, 90, 1);
            number(0, "В сторону", Config.TP_SIDE, -30, 30, 1);
            number(0, "Размер ноги", Config.TP_SCALE, 0.5, 2, 0.05);
            row = 0;
            integer(1, "Длит. анимации", Config.DURATION, 6, 30);
            toggle(1, "Пак выкл. в ударе", Config.PACK_OFF);
            toggle(1, "Опорная стоит", Config.TP_STAND);
            toggle(1, "Полоска КД", Config.COOLDOWN_BAR);
            toggle(1, "Кнопка в паузе", Config.PAUSE_BUTTON);
        } else if (tab == 2) {
            number(0, "Урон (2 = сердце)", Config.DAMAGE, 0, 100, 0.5);
            number(0, "Длина удара", Config.RANGE, 1, 6, 0.1);
            number(0, "Ширина удара", Config.HIT_WIDTH, 0, 1.5, 0.05);
            integer(0, "Целей за удар", Config.TARGETS, 1, 10);
            integer(0, "Кулдаун (20=1с)", Config.COOLDOWN, 0, 200);
            integer(0, "Задержка урона", Config.HIT_DELAY, 1, 20);
            row = 0;
            number(1, "Отталкивание", Config.KNOCKBACK, 0, 8, 0.1);
            number(1, "Подброс", Config.LIFT, 0, 2, 0.05);
            number(1, "Сила на бегу x", Config.SPRINT_MULT, 1, 3, 0.1);
            number(1, "Урон в прыжке x", Config.AIR_MULT, 1, 3, 0.1);
            number(1, "Расход сытости", Config.HUNGER, 0, 4, 0.1);
        } else if (tab == 3) {
            toggle(0, "Двери", Config.DOORS);
            toggle(0, "Люки", Config.TRAPDOORS);
            toggle(0, "Калитки", Config.GATES);
            toggle(0, "Закрывать ударом", Config.CLOSE_DOORS);
            toggle(0, "Обе створки", Config.DOUBLE_DOORS);
            row = 0;
            toggle(1, "Ломать железо", Config.IRON);
            integer(1, "Ударов по железу", Config.IRON_HITS, 2, 5);
            toggle(1, "Уничтожать дверь", Config.IRON_DESTROY);
            toggle(1, "Трещины сверху", Config.CRACK_TOP);
            integer(1, "Починка, сек (0=нет)", Config.REPAIR_SECONDS, 0, 600);
        } else {
            sound("Мимо", Config.SND_MISS, Config.VOL_MISS, Config.PIT_MISS);
            sound("По мобу", Config.SND_HIT, Config.VOL_HIT, Config.PIT_HIT);
            sound("Дерево", Config.SND_WOOD, Config.VOL_WOOD, Config.PIT_WOOD);
            sound("Трещина", Config.SND_IRON, Config.VOL_IRON, Config.PIT_IRON);
            sound("Выбита", Config.SND_IRON_BREAK, Config.VOL_IRON_BREAK, Config.PIT_IRON_BREAK);
            sound("Закрытие", Config.SND_IRON_CLOSE, Config.VOL_IRON_CLOSE, Config.PIT_IRON_CLOSE);
        }
        addRenderableWidget(Button.builder(Component.literal("Сброс вкладки"), x -> {
            resets.forEach(Runnable::run);
            rebuildWidgets();
        }).bounds(width / 2 - 102, height - 23, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), x -> onClose())
                .bounds(width / 2 + 2, height - 23, 100, 20).build());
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
        return 40 + row++ * (tab == 0 ? 20 : 21);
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
        addRenderableWidget(Button.builder(Component.literal(name + ": " + (value.get() ? "да" : "нет")), x -> {
            value.set(!value.get());
            rebuildWidgets();
        }).bounds(colX(col), nextY(), colW(), 20).build());
    }

    private void sound(String name, ForgeConfigSpec.ConfigValue<String> id, ForgeConfigSpec.DoubleValue volume,
                       ForgeConfigSpec.DoubleValue tone) {
        resets.add(() -> { Config.reset(id); Config.reset(volume); Config.reset(tone); });
        int y = 40 + row++ * 24;
        int left = width / 2 - 158;
        int index = -1;
        for (int i = 0; i < SOUNDS.length; i++) {
            if (("minecraft:" + SOUNDS[i][1]).equals(id.get())) index = i;
        }
        int next = (index + 1) % SOUNDS.length;
        String label = index < 0 ? "свой" : SOUNDS[index][0];
        addRenderableWidget(Button.builder(Component.literal(name + ": " + label), x -> {
            id.set("minecraft:" + SOUNDS[next][1]);
            rebuildWidgets();
        }).bounds(left, y, 172, 20).build());
        slider(left + 174, y, 58, "Гр", volume.get(), 0, 2, 0.1, v -> volume.set(v));
        slider(left + 234, y, 58, "Тон", tone.get(), 0.5, 2, 0.1, v -> tone.set(v));
        addRenderableWidget(Button.builder(Component.literal("▶"), x -> {
            ResourceLocation rl = ResourceLocation.tryParse(id.get());
            if (rl != null) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                    SoundEvent.createVariableRangeEvent(rl), tone.get().floatValue(), volume.get().floatValue()));
        }).bounds(left + 294, y, 22, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (tab > 1) renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 6, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partial);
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
