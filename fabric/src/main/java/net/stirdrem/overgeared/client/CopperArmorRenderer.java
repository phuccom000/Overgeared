package net.stirdrem.overgeared.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.item.armor.model.CustomCopperHelmet;
import net.stirdrem.overgeared.item.armor.model.CustomCopperLeggings;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Replaces the vanilla humanoid armor model with the Blockbench-authored geometry for the
 * head and leg slots only - the chestplate/boots keep the vanilla model, matching the
 * original Forge port (which only overrode getHumanoidArmorModel for helmet/leggings).
 */
public class CopperArmorRenderer implements ArmorRenderer {
    private static final ResourceLocation HELMET_TEXTURE = Overgeared.id("textures/models/armor/copper_layer_1.png");
    private static final ResourceLocation LEGGINGS_TEXTURE = Overgeared.id("textures/models/armor/copper_layer_2.png");

    // Built on first render; the layers are built in code, not loaded from resources, so a reload can't change them
    private HumanoidModel<LivingEntity> helmetModel;
    private HumanoidModel<LivingEntity> leggingsModel;

    @Override
    public void render(PoseStack matrices, MultiBufferSource vertexConsumers, ItemStack stack,
                        LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<LivingEntity> contextModel) {
        if (slot == EquipmentSlot.HEAD) {
            if (helmetModel == null) {
                ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(CustomCopperHelmet.LAYER_LOCATION);
                helmetModel = humanoidModelWith(Map.of("head", root.getChild("Head")));
            }
            contextModel.copyPropertiesTo(helmetModel);
            ArmorRenderer.renderPart(matrices, vertexConsumers, light, stack, helmetModel, HELMET_TEXTURE);
        } else if (slot == EquipmentSlot.LEGS) {
            if (leggingsModel == null) {
                ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(CustomCopperLeggings.LAYER_LOCATION);
                leggingsModel = humanoidModelWith(Map.of(
                        "body", root.getChild("Body"),
                        "right_leg", root.getChild("RightLeg"),
                        "left_leg", root.getChild("LeftLeg")));
            }
            contextModel.copyPropertiesTo(leggingsModel);
            ArmorRenderer.renderPart(matrices, vertexConsumers, light, stack, leggingsModel, LEGGINGS_TEXTURE);
        }
    }

    /** A humanoid model showing only the given parts, so it can take the wearer's pose (and baby scaling). */
    private static HumanoidModel<LivingEntity> humanoidModelWith(Map<String, ModelPart> customParts) {
        Map<String, ModelPart> parts = new HashMap<>();
        for (String name : new String[]{"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            parts.put(name, customParts.getOrDefault(name, new ModelPart(Collections.emptyList(), Collections.emptyMap())));
        }
        return new HumanoidModel<>(new ModelPart(Collections.emptyList(), parts));
    }
}
