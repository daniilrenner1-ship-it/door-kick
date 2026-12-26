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

import java.util.function.Consumer;

public class SettingsScreen extends Screen {
    private static final String[][] SOUNDS = {
            {"Зомби ломает дверь", "entity.zombie.break_wooden_door"},
            {"Зомби стучит в дверь", "entity.zombie.attack_wooden_door"},
            {"Зомби бьёт по железу", "entity.zombie.attack_iron_door"},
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

    public SettingsScreen(Screen parent) {
        super(Component.literal("Удар ногой"));
        this.parent = parent;
    }

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
    }

    public boolean previewLeg() {
        return tab == 0;
    }

    @Override
    protected void init() {
        String[] tabs = {"Нога", "Удар и двери", "Звуки"};
        for (int i = 0; i < tabs.length; i++) {
            int n = i;
            Button button = Button.builder(Component.literal(tabs[i]), x -> { tab = n; rebuildWidgets(); })
                    .bounds(5 + i * 104, 18, 100, 20).build();
            button.active = tab != i;
            addRenderableWidget(button);
        }
        row = 0;
        if (tab == 0) {
            number(0, "Влево/вправо", Config.LEG_X, -1, 1, 0.02);
            number(0, "Вниз/вверх", Config.LEG_Y, -1.5, 0.5, 0.02);
            number(0, "Дальше/ближе", Config.LEG_Z, -1, 0.5, 0.02);
            number(0, "Наклон", Config.LEG_ANGLE, -20, 70, 1);
            number(0, "Поворот", Config.LEG_YAW, -45, 45, 1);
            number(0, "Размер (1 лицо)", Config.LEG_SCALE, 0.4, 2.5, 0.05);
            number(0, "Размер (3 лицо)", Config.TP_SCALE, 0.5, 2, 0.05);
            number(0, "Мах (3 лицо)", Config.TP_ANGLE, 40, 130, 1);
            row = 0;
            integer(1, "Длина анимации", Config.DURATION, 6, 30);
            number(1, "Тряска камеры", Config.SHAKE, 0, 8, 0.5);
            toggle(1, "Убирать руки", Config.HIDE_HANDS);
            toggle(1, "Броня на ноге", Config.ARMOR);
        } else if (tab == 1) {
            number(0, "Урон", Config.DAMAGE, 0, 40, 0.5);
            number(0, "Отталкивание", Config.KNOCKBACK, 0, 5, 0.1);
            number(0, "Подброс", Config.LIFT, 0, 1.5, 0.05);
            number(0, "Дальность", Config.RANGE, 1, 5, 0.1);
            integer(0, "Перезарядка (тики)", Config.COOLDOWN, 0, 100);
            row = 0;
            integer(1, "Ударов по железу", Config.IRON_HITS, 2, 5);
            integer(1, "Трещины, сек (0=∞)", Config.REPAIR_SECONDS, 0, 600);
            toggle(1, "Железо ломать совсем", Config.IRON_DESTROY);
            toggle(1, "Закрывать ударом", Config.CLOSE_DOORS);
            toggle(1, "Двойные двери", Config.DOUBLE_DOORS);
        } else {
            sound("Мимо", Config.SND_MISS, Config.VOL_MISS);
            sound("По мобу", Config.SND_HIT, Config.VOL_HIT);
            sound("Дерево", Config.SND_WOOD, Config.VOL_WOOD);
            sound("Железо: трещина", Config.SND_IRON, Config.VOL_IRON);
            sound("Железо: выбита", Config.SND_IRON_BREAK, Config.VOL_IRON_BREAK);
        }
        addRenderableWidget(Button.builder(Component.literal("Готово"), x -> onClose())
                .bounds(width - 85, 18, 80, 20).build());
    }

    private int colX(int col) {
        // на вкладке ноги настройки по краям, чтобы видеть ногу
        if (tab == 0) return col == 0 ? 5 : width - 135;
        return width / 2 + (col == 0 ? -155 : 5);
    }

    private int colW() {
        return tab == 0 ? 130 : 150;
    }

    private void number(int col, String name, ForgeConfigSpec.DoubleValue value, double min, double max, double step) {
        slider(colX(col), 42 + row++ * 22, colW(), name, value.get(), min, max, step, v -> value.set(v));
    }

    private void integer(int col, String name, ForgeConfigSpec.IntValue value, int min, int max) {
        slider(colX(col), 42 + row++ * 22, colW(), name, value.get(), min, max, 1, v -> value.set((int) Math.round(v)));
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
        addRenderableWidget(Button.builder(Component.literal(name + ": " + (value.get() ? "да" : "нет")), x -> {
            value.set(!value.get());
            rebuildWidgets();
        }).bounds(colX(col), 42 + row++ * 22, colW(), 20).build());
    }

    private void sound(String name, ForgeConfigSpec.ConfigValue<String> id, ForgeConfigSpec.DoubleValue volume) {
        int y = 42 + row++ * 22;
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
        }).bounds(left, y, 200, 20).build());
        slider(left + 202, y, 90, "Гр", volume.get(), 0, 2, 0.1, v -> volume.set(v));
        addRenderableWidget(Button.builder(Component.literal("▶"), x -> {
            ResourceLocation rl = ResourceLocation.tryParse(id.get());
            if (rl != null) Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(rl), 1F, volume.get().floatValue()));
        }).bounds(left + 294, y, 22, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (tab != 0) renderBackground(g);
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
