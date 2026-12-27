package com.legkick;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = LegKick.ID, value = Dist.CLIENT)
public class ClientKick {
    public static final KeyMapping KICK = new KeyMapping("key.legkick.kick", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.legkick");
    public static final KeyMapping SETTINGS = new KeyMapping("key.legkick.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.legkick");

    /** id игрока -> тик начала удара */
    private static final Map<Integer, Integer> STARTED = new HashMap<>();
    private static int ticks;
    private static int cooldown;
    private static int frame;
    private static int drawnFrame = -1;
    private static int loweredFrame = -1;
    /** игроки, которым сейчас отключены модели ресурспака */
    private static final Map<Integer, Entity> LOCKED = new HashMap<>();

    @Mod.EventBusSubscriber(modid = LegKick.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Keys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent e) {
            e.register(KICK);
            e.register(SETTINGS);
        }
    }

    public static void start(int entityId) {
        STARTED.put(entityId, ticks);
    }

    /** 0..1 - где сейчас анимация, -1 - удара нет */
    private static float time(int entityId) {
        Integer start = STARTED.get(entityId);
        if (start == null) return -1;
        float t = (ticks - start + Minecraft.getInstance().getFrameTime()) / Config.DURATION.get();
        return t >= 1 ? -1 : Math.max(0, t);
    }

    public static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** фаза удара 0..1 или -1; в настройках нога застывает в вытянутом положении */
    public static float pose(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof SettingsScreen s && s.previewLeg() && mc.player != null && mc.player.getId() == entityId) return 0.35F;
        return time(entityId);
    }

    /** фаза для модели игрока: можно отключить ногу собственного тела в 1 лице (First Person Model) */
    public static float bodyPose(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player && !Config.BODY_LEG.get() && mc.options.getCameraType().isFirstPerson()) return -1;
        return pose(e.getId());
    }

    @SubscribeEvent
    public static void slow(MovementInputUpdateEvent e) {
        float cut = Config.SLOWDOWN.get().floatValue();
        if (cut <= 0 || time(e.getEntity().getId()) < 0) return;
        e.getInput().forwardImpulse *= 1 - cut;
        e.getInput().leftImpulse *= 1 - cut;
    }

    private static boolean hideBecauseLookingDown(LocalPlayer p) {
        int mode = Config.HIDE_DOWN.get();
        boolean on = mode == 1 || (mode == 0 && ModList.get().isLoaded("firstperson"));
        return on && p.getXRot() > Config.DOWN_PITCH.get();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            STARTED.clear();
            return;
        }
        if (mc.isPaused()) return;
        ticks++;
        if (cooldown > 0) cooldown--;
        STARTED.values().removeIf(start -> ticks - start > 40);
        while (SETTINGS.consumeClick()) mc.setScreen(new SettingsScreen(null));
        while (KICK.consumeClick()) {
            LocalPlayer p = mc.player;
            if (cooldown > 0 || !ServerKick.allowed(p)) continue;
            cooldown = Config.COOLDOWN.get();
            start(p.getId());
            Net.CHANNEL.sendToServer(new Net.Kick());
        }
    }

    @SubscribeEvent
    public static void renderTick(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        frame++;
        Minecraft mc = Minecraft.getInstance();
        LOCKED.entrySet().removeIf(entry -> {
            if (Config.PACK_OFF.get() && mc.level != null && pose(entry.getKey()) >= 0) return false;
            EmfCompat.unlock(entry.getValue());
            return true;
        });
        if (mc.level == null || mc.player == null || !Config.PACK_OFF.get()) return;
        for (Entity player : mc.level.players()) {
            if (!LOCKED.containsKey(player.getId()) && pose(player.getId()) >= 0) {
                EmfCompat.lock(player);
                LOCKED.put(player.getId(), player);
            }
        }
    }

    /** вид от 1 лица: рисуем ногу и плавно убираем руки с предметом (и оружие TACZ) */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hand(RenderHandEvent e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        float phase = pose(p.getId());
        if (phase >= 0 && drawnFrame != frame) {
            drawnFrame = frame;
            if (Config.FP_LEG.get() && !hideBecauseLookingDown(p)) {
                LegRender.render(p, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), phase);
            }
        }
        float t = time(p.getId());
        if (t >= 0 && Config.HIDE_HANDS.get() && loweredFrame != frame) {
            // матрица общая для обеих рук, поэтому сдвигаем один раз за кадр
            loweredFrame = frame;
            float down = smooth(t / 0.25F) * smooth((1 - t) / 0.4F);
            e.getPoseStack().translate(0, -Config.LOWER.get().floatValue() * down, 0);
        }
    }

    /** пока нога в воздухе, рукой не бьём */
    @SubscribeEvent
    public static void input(InputEvent.InteractionKeyMappingTriggered e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && time(p.getId()) >= 0 && (e.isAttack() || e.isUseItem())) {
            e.setSwingHand(false);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        float t = time(p.getId());
        if (t > 0.3F && t < 0.7F) {
            float wave = Mth.sin((t - 0.3F) / 0.4F * Mth.PI);
            e.setPitch(e.getPitch() + (float) (wave * Config.SHAKE.get()));
        }
    }

    /** кнопка настроек в меню паузы */
    @SubscribeEvent
    public static void pauseButton(ScreenEvent.Init.Post e) {
        if (e.getScreen() instanceof PauseScreen screen && Config.PAUSE_BUTTON.get()) {
            e.addListener(Button.builder(Component.literal(Lang.t("Удар ногой", "Leg Kick")),
                    b -> Minecraft.getInstance().setScreen(new SettingsScreen(screen))).bounds(5, 5, 90, 20).build());
        }
    }

    /** полоска перезарядки под прицелом */
    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Post e) {
        if (cooldown <= 0 || !Config.COOLDOWN_BAR.get() || e.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) return;
        GuiGraphics g = e.getGuiGraphics();
        int x = e.getWindow().getGuiScaledWidth() / 2 - 8;
        int y = e.getWindow().getGuiScaledHeight() / 2 + 14;
        float ready = 1 - Mth.clamp(cooldown / (float) Math.max(1, Config.COOLDOWN.get()), 0, 1);
        g.fill(x, y, x + 16, y + 2, 0x80000000);
        g.fill(x, y, x + (int) (16 * ready), y + 2, 0xFFFFFFFF);
    }
}
