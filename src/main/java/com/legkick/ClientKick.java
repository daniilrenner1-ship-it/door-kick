package com.legkick;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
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

    private static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** насколько нога выпрямлена: быстрый выброс, короткая задержка, плавный возврат */
    public static float extension(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof SettingsScreen s && s.previewLeg() && mc.player != null && mc.player.getId() == entityId) return 1;
        float t = time(entityId);
        if (t < 0) return 0;
        if (t < 0.35F) return smooth(t / 0.35F);
        if (t < 0.55F) return 1;
        return 1 - smooth((t - 0.55F) / 0.45F);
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
            if (cooldown > 0 || p.isSpectator() || p.isSleeping()) continue;
            cooldown = Config.COOLDOWN.get();
            start(p.getId());
            Net.CHANNEL.sendToServer(new Net.Kick());
        }
    }

    @SubscribeEvent
    public static void renderTick(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) frame++;
    }

    /** вид от 1 лица: рисуем ногу и плавно убираем руки с предметом (и оружие TACZ) */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hand(RenderHandEvent e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        float ext = extension(p.getId());
        if (ext > 0.001F && drawnFrame != frame) {
            drawnFrame = frame;
            LegRender.render(p, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), ext);
        }
        float t = time(p.getId());
        if (t >= 0 && Config.HIDE_HANDS.get() && loweredFrame != frame) {
            // матрица общая для обеих рук, поэтому сдвигаем один раз за кадр
            loweredFrame = frame;
            float down = smooth(t / 0.25F) * smooth((1 - t) / 0.4F);
            e.getPoseStack().translate(0, -0.9F * down, 0);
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
}
