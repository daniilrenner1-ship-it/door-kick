package com.legkick.mixin;

import com.legkick.ClientKick;
import com.legkick.Config;
import com.legkick.KickPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** вид от 3 лица: запоминаем, кто бьёт, а позу ставим перед самой отрисовкой,
 *  чтобы другие моды анимаций её не затёрли */
@Mixin(value = PlayerModel.class, priority = 5000)
public abstract class PlayerModelMixin<T extends LivingEntity> implements KickPose {
    @Unique private float legkick$time = -1;
    /** углы от обычной анимации, чтобы повторный вызов давал тот же результат */
    @Unique private float legkick$x, legkick$y, legkick$z, legkick$left;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void legkick$remember(T entity, float a, float b, float c, float d, float e, CallbackInfo ci) {
        legkick$time = entity instanceof Player ? ClientKick.pose(entity.getId()) : -1;
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        legkick$x = model.rightLeg.xRot;
        legkick$y = model.rightLeg.yRot;
        legkick$z = model.rightLeg.zRot;
        legkick$left = model.leftLeg.xRot;
        legkick$apply();
    }

    @Override
    public void legkick$apply() {
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        ModelPart leg = model.rightLeg;
        float t = legkick$time;
        float scale = 1;
        if (t >= 0) {
            float windup = Config.TP_WINDUP.get().floatValue();
            float kick = -Config.TP_ANGLE.get().floatValue();
            float angle;
            if (t < 0.15F) angle = Mth.lerp(ClientKick.smooth(t / 0.15F), 0, windup);
            else if (t < 0.35F) angle = Mth.lerp(ClientKick.smooth((t - 0.15F) / 0.2F), windup, kick);
            else if (t < 0.55F) angle = kick;
            else angle = Mth.lerp(ClientKick.smooth((t - 0.55F) / 0.45F), kick, 0);
            // вес: во время удара ходьба на эту ногу не влияет
            float w = ClientKick.smooth(t / 0.1F) * ClientKick.smooth((1 - t) / 0.25F);
            float side = Config.TP_SIDE.get().floatValue() * Mth.DEG_TO_RAD;
            leg.xRot = Mth.lerp(w, legkick$x, angle * Mth.DEG_TO_RAD);
            leg.yRot = Mth.lerp(w, legkick$y, -side);
            leg.zRot = Mth.lerp(w, legkick$z, side * 0.5F);
            scale = Mth.lerp(w, 1F, Config.TP_SCALE.get().floatValue());
            if (Config.TP_STAND.get()) {
                model.leftLeg.xRot = Mth.lerp(w, legkick$left, 0);
                model.leftPants.copyFrom(model.leftLeg);
            }
        }
        leg.xScale = scale;
        leg.yScale = t >= 0 ? scale * Config.LEG_LENGTH.get().floatValue() : 1;
        leg.zScale = scale;
        model.rightPants.copyFrom(leg);
    }
}
