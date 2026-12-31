package net.stirdrem.overgeared.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.stirdrem.overgeared.AnvilTier;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.advancement.ModAdvancementTriggers;
import net.stirdrem.overgeared.item.custom.BlueprintItem;
import net.stirdrem.overgeared.block.custom.AbstractSmithingAnvil;
import net.stirdrem.overgeared.platform.Services;
import net.stirdrem.overgeared.recipe.ForgingRecipe;
import net.stirdrem.overgeared.util.ItemStackHandler;
import net.stirdrem.overgeared.util.ModTags;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static net.stirdrem.overgeared.Overgeared.getCooledItem;

/**
 * Shared smithing anvil block entity (forging logic, inventory, sync). Hoppers use the vanilla
 * {@link WorldlyContainer} implementation; on Forge the same rules are exposed as an item-handler
 * capability by {@code ForgeInventoryCapabilities}.
 */
public abstract class AbstractSmithingAnvilBlockEntity extends BlockEntity implements MenuProvider, WorldlyContainer {
    protected static final int INPUT_SLOT = 0;
    protected static final int OUTPUT_SLOT = 10;
    protected boolean needsRecipeUpdate = true;
    protected Optional<ForgingRecipe> cachedRecipe = Optional.empty();
    protected final ItemStackHandler itemHandler = new ItemStackHandler(12) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (!level.isClientSide()) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
            needsRecipeUpdate = true;
        }
    };


    protected final ContainerData data;

    protected int progress;
    protected int maxProgress;
    protected int hitRemains = 0;
    protected long busyUntilGameTime = 0L;
    protected UUID ownerUUID = null;
    protected AnvilTier anvilTier;
    protected long sessionStartTime = 0L; // optional, for timeout logic
    protected ItemStack failedResult;
    protected Player player;
    protected ForgingRecipe lastRecipe = null;
    protected ItemStack lastBlueprint = ItemStack.EMPTY;
    private boolean minigameOn = false;
    protected AbstractSmithingAnvil anvilBlock;
    protected static final int BLUEPRINT_SLOT = 11;

    public AbstractSmithingAnvilBlockEntity(AbstractSmithingAnvil anvilBlock, AnvilTier tier, BlockEntityType<?> type, BlockPos pPos, BlockState pBlockState) {
        super(type, pPos, pBlockState);
        this.anvilTier = tier;
        this.anvilBlock = anvilBlock;
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return switch (pIndex) {
                    case 0 -> AbstractSmithingAnvilBlockEntity.this.progress;
                    case 1 -> AbstractSmithingAnvilBlockEntity.this.maxProgress;
                    case 2 -> AbstractSmithingAnvilBlockEntity.this.hitRemains;
                    default -> 0;
                };
            }

            @Override
            public void set(int pIndex, int pValue) {
                switch (pIndex) {
                    case 0 -> AbstractSmithingAnvilBlockEntity.this.progress = pValue;
                    case 1 -> AbstractSmithingAnvilBlockEntity.this.maxProgress = pValue;
                }
            }

            @Override
            public int getCount() {
                return 3;
            }
        };
    }

    public ItemStack getRenderStack(int index) {
        return itemHandler.getStackInSlot(index);
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.overgeared.smithing_anvil");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("hitRemains", hitRemains);
        tag.putInt("progress", progress);
        tag.putInt("maxProgress", maxProgress);
        tag.put("inventory", itemHandler.serializeNBT());

        if (ownerUUID != null) {
            tag.putUUID("ownerUUID", ownerUUID);
            tag.putLong("sessionStartTime", sessionStartTime);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("inventory")) {
            itemHandler.deserializeNBT(tag.getCompound("inventory"));
        }
        if (tag.contains("hitRemains")) {
            hitRemains = tag.getInt("hitRemains");
        }
        if (tag.contains("progress")) {
            progress = tag.getInt("progress");
        }
        if (tag.contains("maxProgress")) {
            maxProgress = tag.getInt("maxProgress");
        }
        if (tag.hasUUID("ownerUUID")) {
            ownerUUID = tag.getUUID("ownerUUID");
            sessionStartTime = tag.getLong("sessionStartTime");
        } else {
            ownerUUID = null;
            sessionStartTime = 0L;
        }

        // The cached recipe must be recalculated after loading.
        needsRecipeUpdate = true;
        cachedRecipe = Optional.empty();
    }

    public Player getPlayer() {
        return player;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    public void increaseForgingProgress(Level pLevel, BlockPos pPos, BlockState pState) {
        Optional<ForgingRecipe> recipe = getCurrentRecipe();
        if (hasRecipe()) {
            ForgingRecipe currentRecipe = recipe.get();
            maxProgress = currentRecipe.getHammeringRequired();
            increaseCraftingProgress();
            setChanged(pLevel, pPos, pState);

            if (hasProgressFinished()) {
                craftItem();
                resetProgress();
            }
        } else {
            resetProgress();
        }
    }

    public void resetProgress() {
        progress = 0;
        maxProgress = 0;
        lastRecipe = null;
        if (!level.isClientSide()) {
            Services.ANVIL.resetMinigameForPlayer((ServerPlayer) player);
            AbstractSmithingAnvil.setQuality(null);
        }
        player = null;
    }

    protected void craftItem() {
        Optional<ForgingRecipe> opt = getCurrentRecipe();
        if (opt.isEmpty()) return;

        ForgingRecipe recipe = opt.get();
        ItemStack result = recipe.getResultItem(level.registryAccess());
        failedResult = recipe.getFailedResultItem(level.registryAccess());

        // Collect max ingredient quality
        ForgingQuality maxIngredientQuality = null;

        for (int i = 0; i < 9; i++) {
            ItemStack stack = itemHandler.getStackInSlot(i);
            if (!stack.hasTag()) continue;

            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains("ForgingQuality", CompoundTag.TAG_STRING)) {
                continue;
            }

            ForgingQuality q = ForgingQuality.fromString(tag.getString("ForgingQuality"));
            if (q == null) continue;

            if (maxIngredientQuality == null || q.ordinal() > maxIngredientQuality.ordinal()) {
                maxIngredientQuality = q;
            }
        }

        CompoundTag resultTag = result.getTag();
        if (resultTag == null) resultTag = new CompoundTag();
        // Base result NBT
        if (recipe.hasQuality()
                && player != null
                && Overgeared.getConfig().PLAYER_AUTHOR_TOOLTIPS()) {
            resultTag.putString("Creator", player.getName().getString());
        }

        if (recipe.needQuenching()
                && !result.is(ModTags.Items.HEATED_METALS)
                && !result.is(ModTags.Items.HOT_ITEMS)) {
            resultTag.putBoolean("Heated", true);
        }

        boolean failed = false;

        // Quality & minigame resolution
        if (Overgeared.getConfig().ENABLE_MINIGAME()
                && (recipe.hasQuality() || recipe.needsMinigame())) {

            ForgingQuality quality =
                    ForgingQuality.fromString(determineForgingQuality());

            if (quality != null && quality != ForgingQuality.NONE) {

                // Clamp minimum
                ForgingQuality minimum = recipe.getMinimumQuality();
                if (minimum != null && quality.ordinal() < minimum.ordinal()) {
                    quality = minimum;
                }

                // Clamp ingredient max
                if (maxIngredientQuality != null
                        && Overgeared.getConfig().INGREDIENTS_DEFINE_MAX_QUALITY()
                        && quality.ordinal() > maxIngredientQuality.ordinal()) {
                    quality = maxIngredientQuality;
                }

                // PERFECT → MASTER roll
                if (quality == ForgingQuality.PERFECT
                        && Overgeared.getConfig().MASTER_QUALITY_CHANCE() > 0
                        && level.random.nextFloat() < Overgeared.getConfig().MASTER_QUALITY_CHANCE()) {
                    quality = ForgingQuality.MASTER;
                }

                // Apply quality NBT
                if (recipe.hasQuality()) {
                    resultTag.putString("ForgingQuality", quality.getDisplayName());

                    if (player instanceof ServerPlayer serverPlayer) {
                        ModAdvancementTriggers.FORGING_QUALITY
                                .trigger(serverPlayer, quality.getDisplayName());
                    }
                    if (!(result.getItem() instanceof ArmorItem)
                            && !(result.getItem() instanceof ShieldItem)
                            && recipe.hasPolishing()) {
                        resultTag.putBoolean("Polished", false);
                    }
                }
                if (!failedResult.isEmpty() & rollFailure(quality)) {
                    result = failedResult.copy();
                    failed = true;
                }
            }
        }

        // The failed result keeps only its own data: resultTag holds the intended result's tags (its Damage,
        // quality, creator...), and ingredient NBT is meant for that result too
        if (!failed) {
            if (!resultTag.isEmpty())
                result.setTag(resultTag);

            transferIngredientNBT(result, recipe);
        }


        for (int i = 0; i < 9; i++) {
            itemHandler.extractItem(i, 1, false);
        }


        ItemStack existing = itemHandler.getStackInSlot(OUTPUT_SLOT);

        if (existing.isEmpty()) {
            itemHandler.setStackInSlot(OUTPUT_SLOT, result);
            return;
        }

        if (!ItemStack.isSameItemSameTags(existing, result)) return;

        int total = existing.getCount() + result.getCount();
        int max = Math.min(existing.getMaxStackSize(),
                itemHandler.getSlotLimit(OUTPUT_SLOT));

        if (total <= max) {
            existing.grow(result.getCount());
        } else {
            int overflow = total - max;
            existing.setCount(max);

            ItemStack drop = result.copy();
            drop.setCount(overflow);
            Containers.dropItemStack(level,
                    worldPosition.getX(),
                    worldPosition.getY(),
                    worldPosition.getZ(),
                    drop);
        }

        itemHandler.setStackInSlot(OUTPUT_SLOT, existing);
    }

    private boolean rollFailure(ForgingQuality quality) {
        return switch (quality) {
            case POOR -> true;
            case WELL -> level.random.nextFloat()
                    < Overgeared.getConfig().FAIL_ON_WELL_QUALITY_CHANCE();
            case EXPERT -> level.random.nextFloat()
                    < Overgeared.getConfig().FAIL_ON_EXPERT_QUALITY_CHANCE();
            default -> false;
        };
    }

    protected void craftItemWithBlueprint() {

        // Get the crafted output item
        ItemStack result = this.itemHandler.getStackInSlot(OUTPUT_SLOT);

        // Skip blueprint progression if crafting failed
        if (result.isEmpty()) return;

        // Handle blueprint progression (slot 11)
        ItemStack blueprint = this.itemHandler.getStackInSlot(BLUEPRINT_SLOT);
        if (!blueprint.isEmpty() && blueprint.hasTag()) {
            CompoundTag tag = blueprint.getOrCreateTag();

            if (tag.contains("Quality") && tag.contains("Uses")) {
                String currentQualityStr = tag.getString("Quality");
                int uses = tag.getInt("Uses");
                int usesToLevel = BlueprintItem.getUsesToNextLevel(blueprint);

                ForgingQuality currentQuality = ForgingQuality.fromString(currentQualityStr);

                // Attempt to read the ForgingQuality from result
                String forgingQualityStr = anvilBlock.getQuality();
                ForgingQuality resultQuality = ForgingQuality.fromString(forgingQualityStr);

                if (currentQuality != null && !currentQuality.isMaxBlueprintTier()) {
                    if (!Overgeared.getConfig().EXPERT_ABOVE_INCREASE_BLUEPRINT() || resultQuality.ordinal() >= ForgingQuality.EXPERT.ordinal()) {
                        uses += switch (resultQuality) {
                            case PERFECT -> 2;
                            case MASTER -> 3;
                            default -> 1;
                        };
                    }


                    // Level up if threshold reached
                    if (uses >= usesToLevel) {
                        ForgingQuality nextQuality = ForgingQuality.getNext(currentQuality);
                        if (nextQuality != null) {
                            tag.putString("Quality", nextQuality.getDisplayName());
                            tag.putInt("Uses", 0);
                            if (player instanceof ServerPlayer serverPlayer) {
                                if (nextQuality.isMaxBlueprintTier())
                                    ModAdvancementTriggers.MAX_LEVEL_BLUEPRINT.trigger(serverPlayer);
                                ModAdvancementTriggers.BLUEPRINT_QUALITY.trigger(serverPlayer, nextQuality.getDisplayName());
                            }
                        } else {
                            tag.putInt("Uses", usesToLevel); // Clamp
                        }


                    } else {
                        tag.putInt("Uses", uses); // Just increment
                    }

                    blueprint.setTag(tag);
                    this.itemHandler.setStackInSlot(BLUEPRINT_SLOT, blueprint);
                }
            }
        }
    }

    private void transferIngredientNBT(ItemStack result, ForgingRecipe recipe) {
        CompoundTag resultTag = result.getTag();
        if (resultTag == null)
            resultTag = new CompoundTag();

        List<ForgingRecipe.ForgingIngredient> ingredients =
                recipe.getForgingIngredients();

        int transferredDamage = Integer.MAX_VALUE;
        boolean foundDamage = false;

        for (int slot = 0; slot < Math.min(9, ingredients.size()); slot++) {
            ForgingRecipe.ForgingIngredient forgingIngredient =
                    ingredients.get(slot);

            if (!forgingIngredient.transferNbt()) continue;

            ItemStack ingredientStack = itemHandler.getStackInSlot(slot);
            if (ingredientStack.isEmpty()) continue;

            // Damage transfer (lowest)
            if (ingredientStack.isDamageableItem()
                    && result.isDamageableItem()) {

                transferredDamage = Math.min(
                        transferredDamage,
                        ingredientStack.getDamageValue()
                );
                foundDamage = true;
            }

            // NBT transfer
            if (!ingredientStack.hasTag()) continue;

            CompoundTag ingredientTag = ingredientStack.getTag();
            if (ingredientTag == null) continue;

            for (String key : ingredientTag.getAllKeys()) {
                if (key.equals("ForgingQuality")
                        || key.equals("Creator")
                        || key.equals("Heated")
                        || key.equals("Damage")) {
                    continue;
                }

                resultTag.put(key, ingredientTag.get(key).copy());
            }
        }

        if (foundDamage && result.isDamageableItem()) {
            result.setDamageValue(
                    Math.min(transferredDamage, result.getMaxDamage() - 1)
            );
        }

        if (!resultTag.isEmpty()) {
            result.setTag(resultTag);
        }
    }


    public boolean isFailedResult() {
        ItemStack result = this.itemHandler.getStackInSlot(OUTPUT_SLOT);

        return ItemStack.isSameItem(result, failedResult);
    }

    public boolean hasRecipe() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty()) return false;

        ForgingRecipe recipe = recipeOptional.get();

        AnvilTier requiredTier = AnvilTier.fromDisplayName(recipe.getAnvilTier());

        if (requiredTier == null || requiredTier.isEqualOrLowerThan(this.anvilTier)) {
            return false;
        }

        ItemStack resultStack = recipe.getResultItem(level.registryAccess());

        return canInsertItemIntoOutputSlot(resultStack, recipe)
                && canInsertAmountIntoOutputSlot(resultStack.getCount());
    }

    public boolean hasRecipeWithBlueprint() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty()) return false;

        ForgingRecipe recipe = recipeOptional.get();

        // Tier check
        AnvilTier requiredTier = AnvilTier.fromDisplayName(recipe.getAnvilTier());
        if (requiredTier == null || requiredTier.isEqualOrLowerThan(this.anvilTier)) {
            return false;
        }

        ItemStack blueprint = this.itemHandler.getStackInSlot(BLUEPRINT_SLOT);

        if (recipe.requiresBlueprint()) {
            // Must have a valid matching blueprint
            if (blueprint.isEmpty() || !blueprint.hasTag() || !blueprint.getTag().contains("ToolType")) {
                return false;
            }

            String blueprintToolType = blueprint.getTag().getString("ToolType").toLowerCase(Locale.ROOT);
            if (!recipe.getBlueprintTypes().contains(blueprintToolType)) {
                return false;
            }
        } else {
            // Optional blueprint: if present, it must match
            if (!blueprint.isEmpty() && blueprint.hasTag() && blueprint.getTag().contains("ToolType")) {
                String blueprintToolType = blueprint.getTag().getString("ToolType").toLowerCase(Locale.ROOT);
                if (!recipe.getBlueprintTypes().contains(blueprintToolType)) {
                    return false;
                }
            }
        }

        ItemStack resultStack = recipe.getResultItem(level.registryAccess());
        return canInsertItemIntoOutputSlot(resultStack, recipe)
                && canInsertAmountIntoOutputSlot(resultStack.getCount());
    }

    public Optional<ForgingRecipe> getCurrentRecipe() {
        if (level == null) return Optional.empty();

        if (needsRecipeUpdate) {
            SimpleContainer inventory = new SimpleContainer(this.itemHandler.getSlots());
            for (int i = 0; i < 9; i++) {
                inventory.setItem(i, itemHandler.getStackInSlot(i));
            }
            inventory.setItem(11, itemHandler.getStackInSlot(11));

            cachedRecipe = ForgingRecipe.findBestMatch(level, inventory)
                    .filter(this::matchesRecipeExactly);

            needsRecipeUpdate = false;
        }

        return cachedRecipe;
    }

    protected boolean canInsertItemIntoOutputSlot(ItemStack stackToInsert, ForgingRecipe currentRecipe) {
        ItemStack existing = this.itemHandler.getStackInSlot(OUTPUT_SLOT);

        if (!existing.isEmpty() && currentRecipe != null && currentRecipe.hasFailedResult()) {
            return false;
        }

        return existing.isEmpty()
                || ItemStack.isSameItemSameTags(existing, stackToInsert);
    }

    protected boolean canInsertAmountIntoOutputSlot(int count) {
        ItemStack existing = this.itemHandler.getStackInSlot(OUTPUT_SLOT);
        if (existing.isEmpty()) {
            return true;
        }
        return existing.getCount() + count <= existing.getMaxStackSize();
    }

    public boolean hasProgressFinished() {
        return progress >= maxProgress;
    }

    public void increaseCraftingProgress() {
        progress++;

        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        if (data != null) {
            data.set(0, progress);
            data.set(1, maxProgress);
            data.set(2, hitRemains);
        }
    }


    public boolean isBusy(long currentGameTime) {
        return currentGameTime < busyUntilGameTime;
    }

    public void setBusyUntil(long time) {
        this.busyUntilGameTime = time;
        setChanged(level, worldPosition, getBlockState());
    }


    public void tick(Level lvl, BlockPos pos, BlockState st) {
        if (!pos.equals(this.worldPosition)) return; // sanity check
        tickHeatedIngredients(lvl);
        //if (!needsRecipeUpdate) return;
        try {
            // Check if blueprint changed mid-forging
            ItemStack currentBlueprint = this.itemHandler.getStackInSlot(11);
            if (!ItemStack.isSameItemSameTags(currentBlueprint, lastBlueprint)) {
                if (progress > 0 || lastRecipe != null || isMinigameOn()) {
                    resetProgress();
                    setMinigameOn(false);
                    Overgeared.LOGGER.debug("Blueprint changed at {}, minigame reset", pos);
                }
            }
            lastBlueprint = currentBlueprint.copy();

            Optional<ForgingRecipe> currentRecipeOpt = getCurrentRecipe();
            if (currentRecipeOpt.isEmpty()) {
                if (progress > 0 || lastRecipe != null) {
                    resetProgress();
                }
                return;
            }

            ForgingRecipe currentRecipe = currentRecipeOpt.get();

            boolean recipeChanged = false;
            if (lastRecipe != null) {
                recipeChanged = !currentRecipe.getId().equals(lastRecipe.getId());
            } else if (maxProgress > 0) {
                recipeChanged = true;
            }

            if (recipeChanged) {
                resetProgress();
                lastRecipe = currentRecipe;
                return;
            }

            lastRecipe = currentRecipe;

            if (hasRecipe()) {
                maxProgress = currentRecipe.getHammeringRequired();
                hitRemains = maxProgress - progress;
                setChanged(lvl, pos, st);

                if (hasProgressFinished()) {
                    craftItem();
                    resetProgress();
                }
            } else {
                if (progress > 0 || maxProgress > 0) {
                    resetProgress();
                }
            }
        } catch (Exception e) {
            Overgeared.LOGGER.error("Error ticking smithing anvil at {}", pos, e);
            resetProgress();
        }

    }

    public int getHitsRemaining() {
        return maxProgress - progress;
    }

    // Add this method to ensure data sync
    public ContainerData getContainerData() {
        return data;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.put("inventory", itemHandler.serializeNBT());
        tag.putInt("progress", progress);
        tag.putInt("maxProgress", maxProgress);
        tag.putInt("hitRemains", hitRemains);
        return tag;
    }

    protected boolean matchesRecipeExactly(ForgingRecipe recipe) {
        SimpleContainer inventory = new SimpleContainer(this.itemHandler.getSlots()); // 3x3 grid
        // Copy items from input slots (0-8) to our 3x3 grid
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, this.itemHandler.getStackInSlot(i));
        }
        inventory.setItem(11, this.itemHandler.getStackInSlot(11));
        return recipe.matches(inventory, level);
    }

    protected String determineForgingQuality() {
        String quality = anvilBlock.getQuality();
        if (quality == null) return "well";
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        ForgingRecipe recipe = recipeOptional.get();
        if (!recipe.getBlueprintTypes().isEmpty()) {

            ItemStack blueprint = this.itemHandler.getStackInSlot(BLUEPRINT_SLOT);

            // Define tool quality tiers in order of strength
            List<String> qualityTiers = List.of("poor", "well", "expert", "perfect", "master");

            // If blueprint is missing or invalid, fallback logic
            if (blueprint.isEmpty() || !blueprint.hasTag()) {
                return switch (quality.toLowerCase(Locale.ROOT)) {
                    case "poor" -> ForgingQuality.POOR.getDisplayName();
                    default -> "well"; // Cap quality at 'well' without blueprint
                };
            }

            CompoundTag nbt = blueprint.getTag();
            if (nbt == null || !nbt.contains("Quality")) {
                return switch (quality.toLowerCase(Locale.ROOT)) {
                    case "poor" -> ForgingQuality.POOR.getDisplayName();
                    default -> "well"; // Cap quality at 'well' without ToolType
                };
            }

            String blueprintToolType = nbt.getString("Quality").toLowerCase(Locale.ROOT);

            // Determine capped quality
            int anvilTierIndex = qualityTiers.indexOf(quality.toLowerCase(Locale.ROOT));
            int blueprintTierIndex = qualityTiers.indexOf(blueprintToolType);

            // Default to lowest if any tier is missing
            if (anvilTierIndex == -1 || blueprintTierIndex == -1) {
                return ForgingQuality.NONE.getDisplayName();
            }

            int finalIndex = Math.min(anvilTierIndex, blueprintTierIndex);

            switch (qualityTiers.get(finalIndex)) {
                case "poor":
                    return ForgingQuality.POOR.getDisplayName();
                case "expert":
                    return ForgingQuality.EXPERT.getDisplayName();
                case "perfect": {
                    Random random = new Random();

                    // 🔹 Check if any crafting slot contains a Master-quality ingredient
                    boolean hasMasterIngredient = false;
                    for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                        if (i == OUTPUT_SLOT || i == BLUEPRINT_SLOT) continue; // skip output + blueprint
                        ItemStack stack = this.itemHandler.getStackInSlot(i);
                        if (!stack.isEmpty() && stack.hasTag() && stack.getTag().contains("ForgingQuality")) {
                            String ingQuality = stack.getTag().getString("ForgingQuality").toLowerCase(Locale.ROOT);
                            if ("master".equals(ingQuality)) {
                                hasMasterIngredient = true;
                                break;
                            }
                        }
                    }

                    // Normal Master roll from config
                    boolean masterRoll = Overgeared.getConfig().MASTER_QUALITY_CHANCE() != 0
                            && random.nextFloat() < Overgeared.getConfig().MASTER_QUALITY_CHANCE();

                    // Ingredient-based boost
                    boolean ingredientMasterRoll = hasMasterIngredient
                            && random.nextFloat() < Overgeared.getConfig().MASTER_FROM_INGREDIENT_CHANCE();

                    if ("master".equals(blueprintToolType) || masterRoll || ingredientMasterRoll) {
                        return ForgingQuality.MASTER.getDisplayName();
                    } else {
                        return ForgingQuality.PERFECT.getDisplayName();
                    }
                }
                case "master":
                    return ForgingQuality.MASTER.getDisplayName();
                default:
                    return ForgingQuality.WELL.getDisplayName();
            }
        }
        return quality;
    }

    protected String determineForgingQualityNoBlueprint() {
        String quality = anvilBlock.getQuality();
        if (quality == null) {
            return ForgingQuality.POOR.getDisplayName(); // Default quality
        }
        // A recipe that names blueprint types reaches only Well without a blueprint, as on a blueprint anvil
        ForgingQuality q = ForgingQuality.fromString(quality);
        Optional<ForgingRecipe> recipe = getCurrentRecipe();
        if (q != null && q != ForgingQuality.NONE && q.ordinal() > ForgingQuality.WELL.ordinal()
                && Overgeared.getConfig().ENABLE_BLUEPRINT_FORGING()
                && recipe.isPresent() && !recipe.get().getBlueprintTypes().isEmpty()) {
            return ForgingQuality.WELL.getDisplayName();
        }
        if (quality.equals(ForgingQuality.PERFECT.getDisplayName())) {
            Random random = new Random();

            // 🔹 Check if any crafting slot contains a Master-quality ingredient
            boolean hasMasterIngredient = false;
            for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                if (i == OUTPUT_SLOT || i == BLUEPRINT_SLOT) continue; // skip output + blueprint
                ItemStack stack = this.itemHandler.getStackInSlot(i);
                if (!stack.isEmpty() && stack.hasTag() && stack.getTag().contains("ForgingQuality")) {
                    String ingQuality = stack.getTag().getString("ForgingQuality").toLowerCase(Locale.ROOT);
                    if ("master".equals(ingQuality)) {
                        hasMasterIngredient = true;
                        break;
                    }
                }
            }

            // Normal Master roll from config
            boolean masterRoll = Overgeared.getConfig().MASTER_QUALITY_CHANCE() != 0
                    && random.nextFloat() < Overgeared.getConfig().MASTER_QUALITY_CHANCE();

            // Ingredient-based boost
            boolean ingredientMasterRoll = hasMasterIngredient
                    && random.nextFloat() < Overgeared.getConfig().MASTER_FROM_INGREDIENT_CHANCE();

            if (masterRoll || ingredientMasterRoll) {
                return ForgingQuality.MASTER.getDisplayName();
            } else {
                return ForgingQuality.PERFECT.getDisplayName();
            }
        } else
            return quality;
    }

    public String minigameQuality() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty()) {
            return "none"; // no recipe = base fallback
        }

        ForgingRecipe recipe = recipeOptional.get();
        ForgingQuality floor = recipe.getQualityDifficulty();
        if (recipe.getBlueprintTypes().isEmpty()) {
            return floor.getDisplayName();
        }

        String blueprint = blueprintQuality();
        if (floor == ForgingQuality.NONE) {
            return blueprint;
        }
        if (!blueprintSetsDifficulty()) {
            return floor.getDisplayName();
        }

        // quality_difficulty is a minimum: a higher blueprint takes over the difficulty
        ForgingQuality blueprintQuality = ForgingQuality.fromString(blueprint);
        if (blueprintQuality == ForgingQuality.NONE || blueprintQuality.ordinal() < floor.ordinal()) {
            return floor.getDisplayName();
        }
        return blueprintQuality.getDisplayName();
    }

    /**
     * Whether the blueprint slot's quality can raise the minigame difficulty above a recipe's quality_difficulty.
     */
    protected boolean blueprintSetsDifficulty() {
        return true;
    }

    public String blueprintQuality() {
        String quality = anvilBlock.getQuality();
        if (quality == null) {
            return ForgingQuality.NONE.getDisplayName(); // fallback when global quality is missing
        }

        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty()) {
            return "poor"; // no recipe = base fallback
        }

        ForgingRecipe recipe = recipeOptional.get();
        if (!recipe.getBlueprintTypes().isEmpty()) {
            ItemStack blueprint = this.itemHandler.getStackInSlot(BLUEPRINT_SLOT);

            // Quality tiers in order
            List<String> qualityTiers = List.of("poor", "well", "expert", "perfect", "master");

            // Missing or invalid blueprint → cap quality
            String poor = quality.equalsIgnoreCase("poor")
                    ? ForgingQuality.POOR.getDisplayName()
                    : ForgingQuality.NONE.getDisplayName();
            if (blueprint.isEmpty() || !blueprint.hasTag()) {
                return poor;
            }

            CompoundTag nbt = blueprint.getTag();
            if (nbt == null || !nbt.contains("Quality")) {
                return poor;
            }

            String bpQuality = nbt.getString("Quality").toLowerCase(Locale.ROOT);
            // ensure it’s in our tier list, otherwise default
            return qualityTiers.contains(bpQuality) ? bpQuality : ForgingQuality.NONE.getDisplayName();
        }

        return ForgingQuality.NONE.getDisplayName(); // fallback if no blueprint types
    }

    public void setProgress(int progress) {
        this.progress = progress;
        this.setChanged();

        // Force sync to client
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        if (this.data != null) {
            this.data.set(0, progress);
        }
    }

    public int getRequiredProgress() {
        return getCurrentRecipe()
                .map(ForgingRecipe::getHammeringRequired)
                .orElse(0); // default to 0 if recipe is empty
    }

    public int getProgress() {
        if (level != null && level.isClientSide() && data != null) {
            // On client, get from synced container data
            return data.get(0);
        }
        return this.progress;
    }

    public void setOwner(UUID uuid) {
        ownerUUID = uuid;
        sessionStartTime = level.getGameTime();
        setChanged();
    }

    public void clearOwner() {
        ownerUUID = null;
        sessionStartTime = 0L;
        setChanged();
    }

    public boolean isOwnedBy(Player player) {
        return ownerUUID != null && ownerUUID.equals(player.getUUID());
    }

    public boolean isOwnedByOther(Player player) {
        return ownerUUID != null && !ownerUUID.equals(player.getUUID());
    }

    public boolean hasQuality() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty()) return false;

        ForgingRecipe recipe = recipeOptional.get();

        // Only set quality if recipe supports it
        return recipe.hasQuality();
    }

    public boolean needsMinigame() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty()) return false;

        ForgingRecipe recipe = recipeOptional.get();

        // Only set quality if recipe supports it
        return !recipe.hasQuality() && recipe.needsMinigame();
    }

    public ItemStackHandler getItemHandler() {
        return itemHandler;
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public boolean isMinigameOn() {
        return minigameOn;
    }

    public void setMinigameOn(boolean value) {
        this.minigameOn = value;
        setChanged(); // mark dirty for save
    }

    private static final String HEATED_TIME_TAG = "HeatedSince";

    public void tickHeatedIngredients(Level level) {
        if (level.isClientSide) return;
        long tick = level.getGameTime();
        int cooldownTicks = Overgeared.getConfig().HEATED_ITEM_COOLDOWN_TICKS();

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = itemHandler.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            if (!stack.is(ModTags.Items.HEATED_METALS)) continue;

            CompoundTag tag = stack.getTag();
            if (tag == null) tag = new CompoundTag();
            long heatedSince = tag.getLong(HEATED_TIME_TAG);

            // Initialize timestamp if not present
            if (heatedSince == 0L) {
                tag.putLong(HEATED_TIME_TAG, tick);
                continue;
            }

            // Cooldown complete → convert to cooled version
            if (tick - heatedSince >= cooldownTicks) {
                Item cooled = getCooledItem(stack.getItem(), level);
                if (cooled != null) {
                    ItemStack newStack = new ItemStack(cooled, stack.getCount());
                    // Preserve quality or other metadata if needed
                    if (stack.hasTag()) {
                        CompoundTag oldTag = stack.getTag().copy();
                        oldTag.remove(HEATED_TIME_TAG);
                        if (oldTag.isEmpty()) {
                            newStack.setTag(null); // fully clear
                        } else {
                            newStack.setTag(oldTag);
                        }
                    }
                    level.playSound(
                            null,                              // no player (broadcast to all nearby)
                            worldPosition,                     // block position
                            SoundEvents.FIRE_EXTINGUISH,       // extinguish sound
                            SoundSource.BLOCKS,                // sound category
                            1.0F,                              // volume
                            1.0F                               // pitch
                    );
                    itemHandler.setStackInSlot(slot, newStack);
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
        }
    }

    public AnvilTier getAnvilTier() {
        return anvilTier;
    }

    public boolean tryStartMinigame(ServerPlayer player) {

        if (minigameOn) return false;

        if (ownerUUID != null && !ownerUUID.equals(player.getUUID())) {
            return false;
        }

        ownerUUID = player.getUUID();
        minigameOn = true;
        sessionStartTime = level.getGameTime();

        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);

        return true;
    }

    // ---------------- WorldlyContainer (hoppers; Forge wraps this as its item-handler capability) ----------------

    @Override
    public int getContainerSize() {
        return itemHandler.getSlots();
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            if (!itemHandler.getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return itemHandler.getStackInSlot(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return itemHandler.extractItem(slot, amount, false);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return itemHandler.extractItem(slot, itemHandler.getStackInSlot(slot).getCount(), false);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        itemHandler.setStackInSlot(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            itemHandler.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            return new int[]{OUTPUT_SLOT};
        }
        int[] slots = new int[itemHandler.getSlots()];
        for (int i = 0; i < slots.length; i++) slots[i] = i;
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction dir) {
        return dir != Direction.DOWN && itemHandler.isItemValid(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return dir != Direction.DOWN || slot == OUTPUT_SLOT;
    }
}
