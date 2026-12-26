package com.legkick.mixin;

import com.legkick.ClientKick;
import com.legkick.Config;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** вид от 3 лица: двигается только правая нога, руки не трогаем */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void legkick$pose(T entity, float a, float b, float c, float d, float e, CallbackInfo ci) {
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        ModelPart leg = model.rightLeg;
        float ext = entity instanceof Player ? ClientKick.extension(entity.getId()) : 0;
        float scale = 1;
        if (ext > 0.001F) {
            float angle = -Config.TP_ANGLE.get().floatValue() * Mth.DEG_TO_RAD;
            leg.xRot = Mth.lerp(ext, leg.xRot, angle);
            leg.yRot = Mth.lerp(ext, leg.yRot, 0);
            leg.zRot = Mth.lerp(ext, leg.zRot, 0);
            scale = Mth.lerp(ext, 1F, Config.TP_SCALE.get().floatValue());
        }
        leg.xScale = scale;
        leg.yScale = scale;
        leg.zScale = scale;
        model.rightPants.copyFrom(leg);
    }
}
