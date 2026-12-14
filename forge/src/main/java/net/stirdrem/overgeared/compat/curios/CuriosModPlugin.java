package net.stirdrem.overgeared.compat.curios;

import net.stirdrem.overgeared.datapack.quality_attribute.QualityAttributeSettings;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.stirdrem.overgeared.datapack.QualityAttributeReloadListener;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityAttributeDefinition;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityValue;
import net.stirdrem.overgeared.event.ModEvents;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

import java.util.List;

import static net.stirdrem.overgeared.event.ModEvents.createModifiedAttribute;

public class CuriosModPlugin {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCurioAttributes(CurioAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();

        if (!stack.hasTag() || !stack.getTag().contains("ForgingQuality")) return;

        String quality = stack.getTag().getString("ForgingQuality");

        for (QualityAttributeDefinition def :
                QualityAttributeReloadListener.INSTANCE.getAll()) {

            if (!ModEvents.matches(stack, def.targets())) continue;

            QualityAttributeSettings settings = QualityAttributeSettings.current();
            if (settings.skips(def.attribute())) continue;
            QualityValue value = def.qualities().get(quality);
            if (value == null || value.amount() == 0) continue;
            Attribute attribute = ForgeRegistries.ATTRIBUTES
                    .getValue(def.attribute());
            if (attribute == null) continue;

            addCurioModifier(event, attribute, value.amount() * settings.multiplier(), value.operation(), quality);
        }

    }

    private static void addCurioModifier(CurioAttributeModifierEvent event, Attribute attribute, double bonus, AttributeModifier.Operation operation, String quality) {
        Multimap<Attribute, AttributeModifier> originalModifiers = event.getModifiers();

        if (!originalModifiers.containsKey(attribute)) return;

        List<AttributeModifier> modifiers = List.copyOf(originalModifiers.get(attribute));

        for (AttributeModifier modifier : modifiers) {
            //if (modifier.getAmount() == 0) continue;

            if (operation == AttributeModifier.Operation.ADDITION) event.removeModifier(attribute, modifier);
            event.addModifier(attribute, createModifiedAttribute(modifier, bonus, operation, quality));
        }
    }
}
