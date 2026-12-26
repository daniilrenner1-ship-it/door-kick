package com.legkick.mixin;

import com.legkick.KickPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.AgeableListModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AgeableListModel.class, priority = 5000)
public abstract class AgeableListModelMixin {
    @Inject(method = "renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V", at = @At("HEAD"))
    private void legkick$beforeRender(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                                      float r, float g, float b, float a, CallbackInfo ci) {
        if ((Object) this instanceof KickPose kick) kick.legkick$apply();
    }
}
