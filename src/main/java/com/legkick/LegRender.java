package com.legkick;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;

/** нога от 1 лица: берём твой скин и надетую броню */
public class LegRender {
    private static ModelPart leg, pants, innerArmor, outerArmor;

    private static void load() {
        if (leg != null) return;
        var models = Minecraft.getInstance().getEntityModels();
        ModelPart player = models.bakeLayer(ModelLayers.PLAYER);
        leg = player.getChild("right_leg");
        pants = player.getChild("right_pants");
        innerArmor = models.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR).getChild("right_leg");
        outerArmor = models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR).getChild("right_leg");
    }

    public static void render(AbstractClientPlayer p, PoseStack pose, MultiBufferSource buffers, int light, float ext) {
        if (p.isInvisible()) return;
        load();
        float x = Config.LEG_X.get().floatValue();
        float y = Mth.lerp(ext, -1.25F, Config.LEG_Y.get().floatValue());
        float z = Mth.lerp(ext, 0.25F, Config.LEG_Z.get().floatValue());
        float angle = Mth.lerp(ext, -40F, Config.LEG_ANGLE.get().floatValue());
        float scale = Config.LEG_SCALE.get().floatValue();

        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(Config.LEG_YAW.get().floatValue()));
        pose.mulPose(Axis.XP.rotationDegrees(-90F + angle)); // ступнёй вперёд
        pose.mulPose(Axis.YP.rotationDegrees(180F));         // коленом вверх
        pose.scale(scale, scale, scale);

        ResourceLocation skin = p.getSkinTextureLocation();
        draw(leg, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light, 0xFFFFFF);
        draw(pants, pose, buffers.getBuffer(RenderType.entityTranslucent(skin)), light, 0xFFFFFF);
        if (Config.ARMOR.get()) {
            armor(p, EquipmentSlot.LEGS, innerArmor, pose, buffers, light);
            armor(p, EquipmentSlot.FEET, outerArmor, pose, buffers, light);
        }
        pose.popPose();
    }

    private static void armor(AbstractClientPlayer p, EquipmentSlot slot, ModelPart part, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack stack = p.getItemBySlot(slot);
        if (!(stack.getItem() instanceof ArmorItem item) || item.getEquipmentSlot() != slot) return;
        if (stack.getItem() instanceof DyeableLeatherItem dye) {
            layer(p, stack, item, slot, part, pose, buffers, light, dye.getColor(stack), null);
            layer(p, stack, item, slot, part, pose, buffers, light, 0xFFFFFF, "overlay");
        } else {
            layer(p, stack, item, slot, part, pose, buffers, light, 0xFFFFFF, null);
        }
    }

    private static void layer(AbstractClientPlayer p, ItemStack stack, ArmorItem item, EquipmentSlot slot, ModelPart part,
                              PoseStack pose, MultiBufferSource buffers, int light, int color, String type) {
        String name = item.getMaterial().getName();
        String domain = "minecraft";
        int colon = name.indexOf(':');
        if (colon >= 0) {
            domain = name.substring(0, colon);
            name = name.substring(colon + 1);
        }
        String path = domain + ":textures/models/armor/" + name + "_layer_" + (slot == EquipmentSlot.LEGS ? 2 : 1)
                + (type == null ? "" : "_" + type) + ".png";
        String custom = stack.getItem().getArmorTexture(stack, p, slot, type);
        ResourceLocation tex = ResourceLocation.tryParse(custom != null ? custom : path);
        if (tex == null) return;
        draw(part, pose, buffers.getBuffer(RenderType.armorCutoutNoCull(tex)), light, color);
    }

    private static void draw(ModelPart part, PoseStack pose, VertexConsumer buffer, int light, int color) {
        part.setPos(0, 0, 0);
        part.setRotation(0, 0, 0);
        part.visible = true;
        part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY,
                (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1F);
    }
}
