package com.legkick;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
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

    /** строим ногу сами: модель из игры ресурспаки (Fresh Animations) режут на части */
    private static ModelPart cube(int u, int v, float grow, int texHeight) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("leg", CubeListBuilder.create().texOffs(u, v)
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(grow)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, texHeight).bakeRoot().getChild("leg");
    }

    private static void load() {
        if (leg != null) return;
        leg = cube(0, 16, 0F, 64);
        pants = cube(0, 32, 0.25F, 64);
        innerArmor = cube(0, 16, 0.4F, 32);
        outerArmor = cube(0, 16, 0.9F, 32);
    }

    // ключевые кадры: x, y, z, поворот X, Y, Z
    private static final float[] START = {0.27F, -0.46F, -0.15F, -144F, 17F, -12F};
    private static final float[] HIT = {0.08F, -0.28F, -0.45F, -82F, 5F, -4F};
    private static final float[] END = {0.27F, -0.52F, -0.15F, -144F, 17F, -12F};

    /** замах из-под камеры -> выброс -> короткий толчок -> возврат */
    private static float[] frame(float t) {
        float swing = Config.FP_SWING.get().floatValue();
        float[] out = new float[6];
        float push = 0;
        float[] from = START;
        float k = 1; // 1 = точка удара
        if (t < 0.35F) {
            float s = 1 - t / 0.35F;
            k = 1 - s * s * s;
        } else if (t < 0.48F) {
            push = Mth.sin((t - 0.35F) / 0.13F * Mth.PI) * 0.04F * swing;
        } else {
            float s = (t - 0.48F) / 0.52F;
            from = END;
            k = 1 - s * s;
        }
        for (int i = 0; i < 6; i++) out[i] = HIT[i] + (from[i] - HIT[i]) * (1 - k) * swing;
        out[1] += push * 0.3F;
        out[2] -= push * 1.5F;
        out[3] -= push * 40F;
        // плавно выезжает и уезжает за край экрана
        out[1] -= 0.6F * (1 - ClientKick.smooth(t / 0.15F)) + 0.6F * (1 - ClientKick.smooth((1 - t) / 0.2F));
        return out;
    }

    public static void render(AbstractClientPlayer p, PoseStack pose, MultiBufferSource buffers, int light, float t) {
        if (p.isInvisible()) return;
        load();
        float[] f = frame(t);
        float scale = Config.FP_SCALE.get().floatValue();

        pose.pushPose();
        if (!Config.FP_BOB.get()) pose.setIdentity(); // убираем качание камеры при ходьбе
        pose.translate(f[0] + Config.FP_X.get(), f[1] + Config.FP_Y.get(), f[2] + Config.FP_Z.get());
        pose.mulPose(Axis.YP.rotationDegrees(Config.FP_YAW.get().floatValue()));
        pose.mulPose(Axis.XP.rotationDegrees(f[3] + Config.FP_ANGLE.get().floatValue()));
        pose.mulPose(Axis.YP.rotationDegrees(f[4]));
        pose.mulPose(Axis.ZP.rotationDegrees(f[5] + Config.FP_ROLL.get().floatValue()));
        pose.mulPose(Axis.YP.rotationDegrees(180F)); // коленом вверх
        pose.scale(scale, scale * Config.LEG_LENGTH.get().floatValue(), scale);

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
