package net.stirdrem.overgeared.entity.custom;

import com.google.common.collect.Sets;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.stirdrem.overgeared.components.ModComponents;
import net.stirdrem.overgeared.entity.ArrowTier;
import net.stirdrem.overgeared.item.ModItems;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class UpgradeArrowEntity extends PotionArrowEntity {
    private static final EntityDataAccessor<Byte> DATA_TIER =
            SynchedEntityData.defineId(UpgradeArrowEntity.class, EntityDataSerializers.BYTE);

    private final Set<MobEffectInstance> effects = Sets.newHashSet();
    // AbstractArrow no longer exposes its base damage, so keep track of it here.
    private double trackedBaseDamage = 2.0;

    public UpgradeArrowEntity(EntityType<? extends UpgradeArrowEntity> type, ArrowTier tier, Level level, LivingEntity shooter, ItemStack stack, @Nullable ItemStack firedFromWeapon) {
        super(type, level, shooter, stack, firedFromWeapon);
        this.entityData.set(DATA_TIER, (byte) tier.ordinal());
    }

    public UpgradeArrowEntity(EntityType<? extends UpgradeArrowEntity> type, Level level) {
        super(type, level);
    }

    public UpgradeArrowEntity(EntityType<? extends UpgradeArrowEntity> type, ArrowTier tier, Level level, double x, double y, double z, ItemStack stack, @Nullable ItemStack firedFromWeapon) {
        super(type, level, x, y, z, stack, firedFromWeapon);
        this.entityData.set(DATA_TIER, (byte) tier.ordinal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TIER, (byte) ArrowTier.FLINT.ordinal());
    }

    @Override
    protected boolean shouldSpawnCloud() {
        return this.referenceStack.getOrDefault(ModComponents.LINGERING_STATUS.get(), false);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        setBaseDamage(getBaseDamage() * getArrowTier().getDamageBonus());
        super.onHitEntity(result);
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        Entity owner = this.getOwner();
        if (owner == null) {
            owner = this;
        }

        for (MobEffectInstance effect : this.potionContents.getAllEffects()) {
            applyEffect(target, owner, effect, true);
        }
        for (MobEffectInstance effect : this.effects) {
            applyEffect(target, owner, effect, false);
        }
    }

    private void applyEffect(LivingEntity target, Entity owner, MobEffectInstance effect, boolean reduce) {
        if (effect.getEffect().value().isInstantaneous()) {
            if (this.level() instanceof ServerLevel serverLevel) {
                effect.getEffect().value().applyInstantaneousEffect(serverLevel, this, owner, target, effect.getAmplifier(), 1.0D);
            }
            return;
        }
        target.addEffect(reduce ? reducedDuration(effect) : effect, owner);
    }

    @Override
    protected ItemStack getPickupItem() {
        return switch (getArrowTier()) {
            case FLINT -> new ItemStack(Items.ARROW);
            case IRON -> new ItemStack(ModItems.IRON_UPGRADE_ARROW.get());
            case STEEL -> new ItemStack(ModItems.STEEL_UPGRADE_ARROW.get());
            case DIAMOND -> new ItemStack(ModItems.DIAMOND_UPGRADE_ARROW.get());
        };
    }

    @Override
    public void setBaseDamage(double baseDamage) {
        this.trackedBaseDamage = baseDamage;
        super.setBaseDamage(baseDamage);
    }

    public double getBaseDamage() {
        return trackedBaseDamage;
    }

    public ArrowTier getArrowTier() {
        int ordinal = this.entityData.get(DATA_TIER);
        return ArrowTier.values()[ordinal % ArrowTier.values().length];
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Tier", this.entityData.get(DATA_TIER));

        if (!this.effects.isEmpty()) {
            tag.store("CustomPotionEffects", MobEffectInstance.CODEC.listOf(), List.copyOf(this.effects));
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_TIER, tag.getByteOr("Tier", this.entityData.get(DATA_TIER)));
        this.trackedBaseDamage = tag.getDoubleOr("damage", 2.0);

        this.effects.clear();
        tag.read("CustomPotionEffects", MobEffectInstance.CODEC.listOf()).ifPresent(list -> list.forEach(this::addEffect));
    }

    public void addEffect(MobEffectInstance effect) {
        this.effects.add(effect);

        List<MobEffectInstance> all = new ArrayList<>();
        for (MobEffectInstance e : this.potionContents.getAllEffects()) {
            all.add(e);
        }
        all.addAll(this.effects);
        PotionContents combined = new PotionContents(this.potionContents.potion(), this.potionContents.customColor(), all, this.potionContents.customName());
        this.entityData.set(DATA_POTION_COLOR, combined.getColor());
    }
}
