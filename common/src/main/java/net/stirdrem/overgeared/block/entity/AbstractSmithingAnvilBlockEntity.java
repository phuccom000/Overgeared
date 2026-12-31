package net.stirdrem.overgeared.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.stirdrem.overgeared.util.items.IItemHandlerModifiable;
import net.stirdrem.overgeared.util.items.ItemStackHandler;
import net.stirdrem.overgeared.util.items.RecipeWrapper;
import net.stirdrem.overgeared.AnvilTier;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.OvergearedMod;
import net.stirdrem.overgeared.advancement.ModAdvancementTriggers;
import net.stirdrem.overgeared.block.custom.AbstractSmithingAnvil;
import net.stirdrem.overgeared.block.custom.BaseSmithingAnvilBlock;
import net.stirdrem.overgeared.compat.polymorph.Polymorph;
import net.stirdrem.overgeared.components.BlueprintData;
import net.stirdrem.overgeared.components.ModComponents;
import net.stirdrem.overgeared.config.ServerConfig;
import net.stirdrem.overgeared.event.ModEvents;
import net.stirdrem.overgeared.heateditem.HeatedItem;
import net.stirdrem.overgeared.item.custom.BlueprintItem;
import net.stirdrem.overgeared.recipe.ForgingRecipe;
import net.stirdrem.overgeared.screen.AbstractSmithingAnvilMenu;
import net.stirdrem.overgeared.util.ModTags;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public abstract class AbstractSmithingAnvilBlockEntity extends BaseSmithingAnvilBlockEntity implements MenuProvider, WorldlyContainer {
    protected static final int INPUT_SLOT = 0;
    protected static final int OUTPUT_SLOT = 10;

    protected final ContainerData data;
    protected int progress;
    protected int maxProgress;
    protected int hitRemains;
    protected long busyUntilGameTime = 0L;
    protected UUID ownerUUID = null;
    protected Map<BlockPos, UUID> occupiedAnvils = Collections.synchronizedMap(new HashMap<>());
    protected AnvilTier anvilTier;
    protected long sessionStartTime = 0L; // optional, for timeout logic
    protected ItemStack failedResult;
    protected ForgingRecipe lastRecipe = null;
    protected ItemStack lastBlueprint = ItemStack.EMPTY;
    private boolean minigameOn = false;
    private long lastCraftTick = -1;
    protected AbstractSmithingAnvil anvilBlock;
    protected static final int BLUEPRINT_SLOT = 11;
    protected boolean hasHeatedItems = false;

    // Define slot indices
    private static final int[] TOP_SLOTS = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8}; // input grid
    private static final int[] BOTTOM_SLOTS = new int[]{OUTPUT_SLOT};
    private static final int[] SIDE_SLOTS = new int[0]; // nothing on sides

    public AbstractSmithingAnvilBlockEntity(AbstractSmithingAnvil anvilBlock, AnvilTier tier, BlockEntityType<?> type,
                                            BlockPos pPos, BlockState pBlockState) {
        super(anvilBlock, type, pPos, pBlockState);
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

    public static void applyForgingQuality(ItemStack stack, ForgingQuality quality) {
        stack.set(ModComponents.FORGING_QUALITY.get(), quality);
    }

    @Override
    protected void onSlotChanged(int slot) {
        if (slot < 9 &&
                HeatedItem.isHeated(itemHandler.getStackInSlot(slot))) {
            hasHeatedItems = true;
        }
    }

    public ItemStack getRenderStack(int index) {
        return itemHandler.getStackInSlot(index);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.overgeared.smithing_anvil");
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return switch (side) {
            case UP -> TOP_SLOTS;
            case DOWN -> BOTTOM_SLOTS;
            default -> SIDE_SLOTS;
        };
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack itemStack, @Nullable Direction side) {
        // Only allow insertion from the top into input grid
        if (side == Direction.UP) {
            // Input slots should be indices 0–8
            return index >= 0 && index < 9;
        }
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction side) {
        // Only allow extraction from bottom from the output slot
        return side == Direction.DOWN && index == OUTPUT_SLOT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("hitRemains", hitRemains);
        tag.putInt("progress", progress);
        tag.putInt("maxProgress", maxProgress);
        tag.put("inventory", itemHandler.serializeNBT(registries));

        if (ownerUUID != null) {
            tag.putUUID("ownerUUID", ownerUUID);
            tag.putLong("sessionStartTime", sessionStartTime);
        }

        // Save occupiedAnvils
        ListTag occupiedList = new ListTag();
        for (Map.Entry<BlockPos, UUID> entry : occupiedAnvils.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            BlockPos pos = entry.getKey();
            entryTag.putInt("x", pos.getX());
            entryTag.putInt("y", pos.getY());
            entryTag.putInt("z", pos.getZ());
            entryTag.putUUID("uuid", entry.getValue());
            occupiedList.add(entryTag);
        }
        tag.put("occupiedAnvils", occupiedList);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("inventory")) {
            itemHandler.deserializeNBT(registries, tag.getCompound("inventory"));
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
        }

        // Load occupiedAnvils
        occupiedAnvils.clear();
        if (tag.contains("occupiedAnvils", CompoundTag.TAG_LIST)) {
            ListTag occupiedList = tag.getList("occupiedAnvils", CompoundTag.TAG_COMPOUND);
            for (int i = 0; i < occupiedList.size(); i++) {
                CompoundTag entryTag = occupiedList.getCompound(i);
                int x = entryTag.getInt("x");
                int y = entryTag.getInt("y");
                int z = entryTag.getInt("z");
                UUID uuid = entryTag.getUUID("uuid");
                occupiedAnvils.put(new BlockPos(x, y, z), uuid);
            }
        }
    }

    @Override
    public void increaseForgingProgress(Level pLevel, BlockPos pPos, BlockState pState) {
        Optional<ForgingRecipe> recipe = getCurrentRecipe();
        if (hasRecipe()) {
            ForgingRecipe currentRecipe = recipe.get();
            maxProgress = currentRecipe.getHammeringRequired();
            increaseCraftingProgress();
            setChanged(pLevel, pPos, pState);

            if (hasProgressFinished()) {
                craftItem();
                resetProgress(anvilBlock);
            }
        } else {
            resetProgress(anvilBlock);
        }
    }

    public void resetProgress(BaseSmithingAnvilBlock anvilBlock) {
        progress = 0;
        maxProgress = 0;
        lastRecipe = null;
        if (level != null && !level.isClientSide()) {
            if (minigameOn)
                lastCraftTick = level.getGameTime();
            ModEvents.resetMinigameForPlayer((ServerPlayer) player);
            anvilBlock.setQuality(null);
        }
        player = null;
    }

    @Override
    public void craftItem() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty())
            return;

        ForgingRecipe recipe = recipeOptional.get();
        ItemStack result = recipe.getResultItem(getLevel().registryAccess());
        failedResult = recipe.getFailedResultItem(getLevel().registryAccess());
        ForgingQuality minimumQuality = recipe.getMinimumQuality();
        // Only set quality if recipe supports it

        ForgingQuality maxIngredientQuality = null;
        for (int i = 0; i < 9; i++) {
            ItemStack ingredient = itemHandler.getStackInSlot(i);
            ForgingQuality quality = ingredient.get(ModComponents.FORGING_QUALITY.get());
            if (quality != null
                    && (maxIngredientQuality == null || quality.ordinal() > maxIngredientQuality.ordinal())) {
                maxIngredientQuality = quality;
            }
        }

        if (recipe.hasQuality() && player != null && ServerConfig.PLAYER_AUTHOR_TOOLTIPS.get()) {
            result.set(ModComponents.CREATOR.get(), player.getName().getString());
        }

        if (recipe.hasQuality()) {
            if (ServerConfig.ENABLE_MINIGAME.get()) {
                ForgingQuality quality = determineForgingQuality();
                if (!Objects.equals(quality, ForgingQuality.NONE)) {
                    if (quality != null) {
                        // Clamp to minimum quality if needed
                        if (minimumQuality != null && quality.ordinal() < minimumQuality.ordinal()) {
                            quality = minimumQuality;
                        }
                        // Clamp to maximum quality
                        if (maxIngredientQuality != null && quality.ordinal() > maxIngredientQuality.ordinal()
                                && ServerConfig.INGREDIENTS_DEFINE_MAX_QUALITY.get()) {
                            quality = maxIngredientQuality;
                        }

                        if (quality == ForgingQuality.PERFECT) {
                            if (ServerConfig.MASTER_QUALITY_CHANCE.get() != 0 &&
                                    new Random().nextFloat() < ServerConfig.MASTER_QUALITY_CHANCE.get()) {
                                quality = ForgingQuality.MASTER;
                            }
                        }
                        result.set(ModComponents.FORGING_QUALITY.get(), quality);

                        if (player instanceof ServerPlayer serverPlayer) {
                            ModAdvancementTriggers.FORGING_QUALITY.get()
                                    .trigger(serverPlayer, quality.getDisplayName());
                        }
                        if (!(result.getItem() instanceof ArmorItem) &&
                                !(result.getItem() instanceof ShieldItem) &&
                                recipe.hasPolishing()) {
                            result.set(ModComponents.POLISHED.get(), false);
                        }
                        if (recipe.needQuenching()
                                && (!result.is(ModTags.Items.HEATED_METALS) || !result.is(ModTags.Items.HOT_ITEMS))) {
                            result.set(ModComponents.HEATED_COMPONENT.get(), true);
                        }
                    }
                }
            }
        } else if (recipe.needsMinigame()) {
            // Handle minigame result without quality
            if (ServerConfig.ENABLE_MINIGAME.get()) {
                ForgingQuality quality = determineForgingQuality();
                if (!Objects.equals(quality, ForgingQuality.NONE)) {
                    boolean fail = false;

                    if (quality.equals(ForgingQuality.POOR)) {
                        fail = true;
                    } else if (quality.equals(ForgingQuality.WELL)) {
                        float failChance = ServerConfig.FAIL_ON_WELL_QUALITY_CHANCE.get().floatValue();
                        fail = new Random().nextFloat() < failChance;
                    } else if (quality.equals(ForgingQuality.EXPERT)) {
                        float failChance = ServerConfig.FAIL_ON_EXPERT_QUALITY_CHANCE.get().floatValue();
                        fail = new Random().nextFloat() < failChance;
                    }

                    if (fail) {
                        result = failedResult.copy();
                    }
                }
            }
        }

        // Extract ingredients
        for (int i = 0; i < 9; i++) {
            this.itemHandler.extractItem(i, 1, false);
        }

        ItemStack existing = this.itemHandler.getStackInSlot(OUTPUT_SLOT);

        if (existing.isEmpty()) {
            // If the output slot is empty, just set the result
            this.itemHandler.setStackInSlot(OUTPUT_SLOT, result);
        } else if (ItemStack.isSameItemSameComponents(existing, result)) {
            // If the same item (with same NBT), try to stack them
            int total = existing.getCount() + result.getCount();
            int maxSize = Math.min(existing.getMaxStackSize(), this.itemHandler.getSlotLimit(OUTPUT_SLOT));

            if (total <= maxSize) {
                existing.grow(result.getCount());
                this.itemHandler.setStackInSlot(OUTPUT_SLOT, existing);
            } else {
                // If not all items fit, grow to max and optionally handle overflow
                int remainder = total - maxSize;
                existing.setCount(maxSize);
                this.itemHandler.setStackInSlot(OUTPUT_SLOT, existing);

                // Handle remainder if needed (e.g. drop, store elsewhere, etc.)
                ItemStack overflow = result.copy();
                overflow.setCount(remainder);
                // Example: drop the overflow into the world
                Containers.dropItemStack(getLevel(), getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ(),
                        overflow);
            }
        }
    }

    protected void craftItemWithBlueprint() {

        // Get the crafted output item
        ItemStack result = this.itemHandler.getStackInSlot(OUTPUT_SLOT);

        // Skip blueprint progression if crafting failed
        if (result.isEmpty())
            return;

        // Handle blueprint progression (slot 11)
        ItemStack blueprint = this.itemHandler.getStackInSlot(BLUEPRINT_SLOT);
        BlueprintData blueprintData = blueprint.get(ModComponents.BLUEPRINT_DATA.get());
        if (blueprint.isEmpty() || blueprintData == null)
            return;
        ForgingQuality currentQuality = ForgingQuality.fromBlueprintString(blueprintData.quality());

        // Max-tier blueprints don't progress (check before looking up uses-to-next-level, which they don't have)
        if (currentQuality == null || currentQuality.isMaxBlueprintLevel())
            return;

        int uses = blueprintData.uses();
        int usesToLevel = BlueprintItem.getUsesToNextLevel(blueprint);

        // Attempt to read the ForgingQuality from result
        ForgingQuality resultQuality = anvilBlock.getQuality();
        if (!ServerConfig.EXPERT_ABOVE_INCREASE_BLUEPRINT.get()
                || resultQuality.ordinal() >= ForgingQuality.EXPERT.ordinal()) {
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
                BlueprintData newData = blueprintData
                        .withQuality(nextQuality.getDisplayName())
                        .withUses(0);
                blueprint.set(ModComponents.BLUEPRINT_DATA.get(), newData);
                if (player instanceof ServerPlayer serverPlayer) {
                    if (nextQuality.isMaxBlueprintLevel())
                        ModAdvancementTriggers.MAX_LEVEL_BLUEPRINT.get().trigger(serverPlayer);
                    ModAdvancementTriggers.BLUEPRINT_QUALITY.get().trigger(serverPlayer, nextQuality.getDisplayName());
                }
            } else {
                blueprint.set(ModComponents.BLUEPRINT_DATA.get(), blueprintData.withUses(usesToLevel)); // Clamp
            }
        } else {
            blueprint.set(ModComponents.BLUEPRINT_DATA.get(), blueprintData.withUses(uses)); // Just increment
        }

        this.itemHandler.setStackInSlot(BLUEPRINT_SLOT, blueprint);
    }

    @Override
    public boolean isFailedResult() {
        ItemStack result = this.itemHandler.getStackInSlot(OUTPUT_SLOT);

        return ItemStack.isSameItem(result, failedResult);
    }

    @Override
    public boolean hasRecipe() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty())
            return false;

        ForgingRecipe recipe = recipeOptional.get();
        AnvilTier requiredTier = AnvilTier.fromDisplayName(recipe.getAnvilTier());

        // Safely skip if tier is invalid
        if (requiredTier == null || requiredTier.isEqualOrLowerThan(this.anvilTier)) {
            return false;
        }

        ItemStack resultStack = recipe.getResultItem(level.registryAccess());
        return canInsertItemIntoOutputSlot(resultStack, recipe)
                && canInsertAmountIntoOutputSlot(resultStack.getCount());
    }

    public boolean hasRecipeWithBlueprint() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty())
            return false;

        ForgingRecipe recipe = recipeOptional.get();

        // Tier check
        AnvilTier requiredTier = AnvilTier.fromDisplayName(recipe.getAnvilTier());
        if (requiredTier == null || requiredTier.isEqualOrLowerThan(this.anvilTier)) {
            return false;
        }

        ItemStack blueprint = this.itemHandler.getStackInSlot(BLUEPRINT_SLOT);
        BlueprintData blueprintData = blueprint.get(ModComponents.BLUEPRINT_DATA.get());

        if (recipe.requiresBlueprint()) {
            // Must have a valid matching blueprint
            if (blueprint.isEmpty() || blueprintData == null) {
                return false;
            }

            String blueprintToolType = blueprintData.toolType().toLowerCase(Locale.ROOT);
            if (!recipe.getBlueprintTypes().contains(blueprintToolType)) {
                return false;
            }
        } else {
            // Optional blueprint: if present, it must match
            if (!blueprint.isEmpty() && blueprintData != null) {
                String blueprintToolType = blueprintData.toolType().toLowerCase(Locale.ROOT);
                if (!recipe.getBlueprintTypes().contains(blueprintToolType)) {
                    return false;
                }
            }
        }

        ItemStack resultStack = recipe.getResultItem(level.registryAccess());
        return canInsertItemIntoOutputSlot(resultStack, recipe)
                && canInsertAmountIntoOutputSlot(resultStack.getCount());
    }

    @Override
    public Optional<ForgingRecipe> getCurrentRecipe() {
        return getCurrentRecipeHolder().map(RecipeHolder::value);
    }

    public Optional<RecipeHolder<ForgingRecipe>> getCurrentRecipeHolder() {
        // Create a wrapper that only exposes the slots needed for recipe matching
        if (level == null) return Optional.empty();

        // Check if we have an input
        boolean hasAnyInput = false;
        for (int i = 0; i < 9; i++) {
            if (!itemHandler.getStackInSlot(i).isEmpty()) {
                hasAnyInput = true;
                break;
            }
        }
        if (!hasAnyInput) {
            return Optional.empty();
        }

        ItemStackHandler recipeHandler = new ItemStackHandler(12);
        for (int i = 0; i < 9; i++) {
            recipeHandler.setStackInSlot(i, itemHandler.getStackInSlot(i));
        }
        recipeHandler.setStackInSlot(11, itemHandler.getStackInSlot(11));

        RecipeWrapper recipeInput = new RecipeWrapper(recipeHandler);

        // Try to use Polymorph's selected recipe if available
        Optional<RecipeHolder<ForgingRecipe>> polymorphRecipe = Polymorph.getSelectedRecipe(this, recipeInput);
        if (polymorphRecipe.isPresent()) {
            return polymorphRecipe.filter(holder -> matchesRecipeExactly(holder.value()));
        }

        // Fallback to best match when Polymorph is not available
        return ForgingRecipe.findBestMatchHolder(level, recipeInput)
                .filter(holder -> matchesRecipeExactly(holder.value()));
    }

    protected boolean canInsertItemIntoOutputSlot(ItemStack stackToInsert, ForgingRecipe currentRecipe) {
        ItemStack existing = this.itemHandler.getStackInSlot(OUTPUT_SLOT);
        if (!existing.isEmpty() && currentRecipe != null && currentRecipe.hasFailedResult()) {
            return false;
        }

        return (existing.isEmpty() || ItemStack.isSameItemSameComponents(existing, stackToInsert));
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
        if (!pos.equals(this.worldPosition))
            return; // sanity check
        tickHeatedIngredients(lvl, pos, st);
        try {
            // Check if blueprint changed mid-forging
            ItemStack currentBlueprint = this.itemHandler.getStackInSlot(11);
            if (!ItemStack.isSameItemSameComponents(currentBlueprint, lastBlueprint)) {
                if (progress > 0 || lastRecipe != null || isMinigameOn()) {
                    resetProgress(anvilBlock);
                    setMinigameOn(false);
                    OvergearedMod.LOGGER.debug("Blueprint changed at {}, minigame reset", pos);
                }
            }
            lastBlueprint = currentBlueprint.copy();

            Optional<ForgingRecipe> currentRecipeOpt = getCurrentRecipe();
            if (currentRecipeOpt.isEmpty()) {
                if (progress > 0 || lastRecipe != null) {
                    resetProgress(anvilBlock);
                }
                return;
            }

            ForgingRecipe currentRecipe = currentRecipeOpt.get();

            boolean recipeChanged = false;
            if (lastRecipe != null) {
                // Compare recipes by their result items since Recipe.getId() is not available
                // in 1.21+
                // Recipes are wrapped in RecipeHolder, but we're working with the raw recipe
                // here
                ItemStack currentResult = currentRecipe.getResultItem(level.registryAccess());
                ItemStack lastResult = lastRecipe.getResultItem(level.registryAccess());
                recipeChanged = !ItemStack.isSameItemSameComponents(currentResult, lastResult);
            } else if (maxProgress > 0) {
                recipeChanged = true;
            }

            if (recipeChanged) {
                resetProgress(anvilBlock);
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
                    resetProgress(anvilBlock);
                }
            } else {
                if (progress > 0 || maxProgress > 0) {
                    resetProgress(anvilBlock);
                }
            }
        } catch (Exception e) {
            OvergearedMod.LOGGER.error("Error ticking smithing anvil at {}", pos, e);
            resetProgress(anvilBlock);
        }
    }

    @Override
    public int getHitsRemaining() {
        return hitRemains;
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
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.put("inventory", itemHandler.serializeNBT(registries));
        tag.putInt("progress", progress);
        tag.putInt("maxProgress", maxProgress);
        tag.putInt("hitRemains", hitRemains);
        return tag;
    }

    // Overrides NeoForge's IBlockEntityExtension#handleUpdateTag; vanilla only calls loadWithComponents.
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        this.loadWithComponents(tag, registries);
        if (tag.contains("progress")) {
            this.progress = tag.getInt("progress");
        }
        if (tag.contains("maxProgress")) {
            this.maxProgress = tag.getInt("maxProgress");
        }
        if (tag.contains("hitRemains")) {
            this.hitRemains = tag.getInt("hitRemains");
        }
    }

    protected boolean matchesRecipeExactly(ForgingRecipe recipe) {
        // Create a wrapper for recipe matching
        ItemStackHandler recipeHandler = new ItemStackHandler(12);
        // Copy items from input slots (0-8) to our 3x3 grid
        for (int i = 0; i < 9; i++) {
            recipeHandler.setStackInSlot(i, this.itemHandler.getStackInSlot(i));
        }
        recipeHandler.setStackInSlot(11, this.itemHandler.getStackInSlot(11));
        RecipeWrapper recipeInput = new RecipeWrapper(recipeHandler);
        return recipe.matches(recipeInput, level);
    }

    @Override
    protected ForgingQuality determineForgingQuality() {
        ForgingQuality quality = anvilBlock.getQuality();
        if (quality == null)
            return ForgingQuality.WELL;
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        ForgingRecipe recipe = recipeOptional.get();
        if (!recipe.getBlueprintTypes().isEmpty()) {

            ItemStack blueprint = this.itemHandler.getStackInSlot(BLUEPRINT_SLOT);
            BlueprintData blueprintData = blueprint.get(ModComponents.BLUEPRINT_DATA.get());

            // Define tool quality tiers in order of strength
            List<String> qualityTiers = List.of("poor", "well", "expert", "perfect", "master");

            // If blueprint is missing or invalid, fallback logic
            if (blueprint.isEmpty() || blueprintData == null) {
                return switch (quality) {
                    case ForgingQuality.POOR -> ForgingQuality.POOR;
                    default -> ForgingQuality.WELL; // Cap quality at 'well' without blueprint
                };
            }

            String blueprintQualityStr = blueprintData.quality().toLowerCase(java.util.Locale.ROOT);

            // Determine capped quality
            int anvilTierIndex = qualityTiers.indexOf(quality.getDisplayName().toLowerCase(java.util.Locale.ROOT));
            int blueprintTierIndex = qualityTiers.indexOf(blueprintQualityStr);

            // Default to lowest if any tier is missing
            if (anvilTierIndex == -1 || blueprintTierIndex == -1) {
                return ForgingQuality.NONE;
            }

            int finalIndex = Math.min(anvilTierIndex, blueprintTierIndex);

            switch (qualityTiers.get(finalIndex)) {
                case "poor":
                    return ForgingQuality.POOR;
                case "expert":
                    return ForgingQuality.EXPERT;
                case "perfect": {
                    Random random = new Random();

                    // Check if any crafting slot contains a Master-quality ingredient
                    boolean hasMasterIngredient = false;
                    for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                        if (i == OUTPUT_SLOT || i == BLUEPRINT_SLOT)
                            continue; // skip output + blueprint
                        ItemStack stack = this.itemHandler.getStackInSlot(i);
                        ForgingQuality ingQuality = stack.get(ModComponents.FORGING_QUALITY.get());
                        if (!stack.isEmpty() && ingQuality == ForgingQuality.MASTER) {
                            hasMasterIngredient = true;
                            break;
                        }
                    }

                    // Normal Master roll from config
                    boolean masterRoll = ServerConfig.MASTER_QUALITY_CHANCE.get() != 0
                            && random.nextFloat() < ServerConfig.MASTER_QUALITY_CHANCE.get();

                    // Ingredient-based boost
                    boolean ingredientMasterRoll = hasMasterIngredient
                            && random.nextFloat() < ServerConfig.MASTER_FROM_INGREDIENT_CHANCE.get();

                    if ("master".equals(blueprintQualityStr) || masterRoll || ingredientMasterRoll) {
                        return ForgingQuality.MASTER;
                    } else {
                        return ForgingQuality.PERFECT;
                    }
                }
                case "master":
                    return ForgingQuality.MASTER;
                default:
                    return ForgingQuality.WELL;
            }
        }
        return quality;
    }

    @Override
    protected ForgingQuality determineForgingQualityNoBlueprint() {
        // Get quality from anvil or use default if null
        ForgingQuality quality = anvilBlock.getQuality();
        if (quality == null) {
            return ForgingQuality.POOR; // Default quality
        }
        // A recipe that names blueprint types reaches only Well without a blueprint, as on a blueprint anvil
        Optional<ForgingRecipe> recipe = getCurrentRecipe();
        if (quality != ForgingQuality.NONE && quality.ordinal() > ForgingQuality.WELL.ordinal()
                && ServerConfig.ENABLE_BLUEPRINT_FORGING.get()
                && recipe.isPresent() && !recipe.get().getBlueprintTypes().isEmpty()) {
            return ForgingQuality.WELL;
        }
        if (quality.equals(ForgingQuality.PERFECT)) {
            Random random = new Random();

            // 🔹 Check if any crafting slot contains a Master-quality ingredient
            boolean hasMasterIngredient = false;
            for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                if (i == OUTPUT_SLOT || i == BLUEPRINT_SLOT)
                    continue; // skip output + blueprint
                ItemStack stack = this.itemHandler.getStackInSlot(i);
                ForgingQuality ingQuality = stack.get(ModComponents.FORGING_QUALITY.get());
                if (!stack.isEmpty() && ingQuality == ForgingQuality.MASTER) {
                    hasMasterIngredient = true;
                    break;
                }
            }

            // Normal Master roll from config
            boolean masterRoll = ServerConfig.MASTER_QUALITY_CHANCE.get() != 0
                    && random.nextFloat() < ServerConfig.MASTER_QUALITY_CHANCE.get();

            // Ingredient-based boost
            boolean ingredientMasterRoll = hasMasterIngredient
                    && random.nextFloat() < ServerConfig.MASTER_FROM_INGREDIENT_CHANCE.get();

            if (masterRoll || ingredientMasterRoll) {
                return ForgingQuality.MASTER;
            } else {
                return ForgingQuality.PERFECT;
            }
        } else
            return quality;
    }

    @Override
    public ForgingQuality minigameQuality() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty()) {
            return ForgingQuality.NONE; // no recipe = base fallback
        }

        ForgingRecipe recipe = recipeOptional.get();
        ForgingQuality floor = recipe.getQualityDifficulty();
        if (recipe.getBlueprintTypes().isEmpty()) {
            return floor;
        }

        // quality_difficulty is a minimum: a higher blueprint takes over the difficulty
        ForgingQuality blueprintQuality = qualityFromBlueprint();
        if (floor == ForgingQuality.NONE) {
            return blueprintQuality;
        }
        if (blueprintQuality == ForgingQuality.NONE || blueprintQuality.ordinal() < floor.ordinal()) {
            return floor;
        }
        return blueprintQuality;
    }

    @Override
    public ForgingQuality qualityFromBlueprint() {
        ForgingQuality quality = anvilBlock.getQuality();
        if (quality == null) {
            return ForgingQuality.NONE; // fallback when global quality is missing
        }

        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty()) {
            return ForgingQuality.POOR; // no recipe = base fallback
        }

        ForgingRecipe recipe = recipeOptional.get();
        if (!recipe.getBlueprintTypes().isEmpty()) {
            ItemStack blueprint = this.itemHandler.getStackInSlot(BLUEPRINT_SLOT);

            // Quality tiers in order
            List<ForgingQuality> qualityTiers = List.of(ForgingQuality.POOR, ForgingQuality.WELL, ForgingQuality.EXPERT,
                    ForgingQuality.PERFECT, ForgingQuality.MASTER);

            // Missing or invalid blueprint → cap quality
            String poor = quality.equals(ForgingQuality.POOR)
                    ? ForgingQuality.POOR.getDisplayName()
                    : ForgingQuality.NONE.getDisplayName();
            BlueprintData blueprintData = blueprint.get(ModComponents.BLUEPRINT_DATA.get());
            if (blueprint.isEmpty() || blueprintData == null) {
                return ForgingQuality.fromString(poor);
            }

            String bpQuality = blueprintData.quality().toLowerCase(java.util.Locale.ROOT);
            // ensure it’s in our tier list, otherwise default
            return qualityTiers.contains(ForgingQuality.fromString(bpQuality)) ? ForgingQuality.fromString(bpQuality)
                    : ForgingQuality.NONE;
        }

        return ForgingQuality.NONE; // fallback if no blueprint types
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

    @Override
    public void setOwner(UUID uuid) {
        ownerUUID = uuid;
        sessionStartTime = level.getGameTime();
        setChanged();
    }

    @Override
    public void clearOwner() {
        ownerUUID = null;
        sessionStartTime = 0L;
        setChanged();
    }

    public boolean isOwnedBy(Player player) {
        return ownerUUID != null && ownerUUID.equals(player.getUUID());
    }

    public boolean isOwned() {
        return ownerUUID != null;
    }

    public UUID getOccupiedAnvil(BlockPos pos) {
        return occupiedAnvils.get(pos);
    }

    public void putOccupiedAnvil(BlockPos pos, UUID me) {
        occupiedAnvils.put(pos, me);
    }

    @Override
    public boolean hasQuality() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty())
            return false;

        ForgingRecipe recipe = recipeOptional.get();

        // Only set quality if recipe supports it
        return recipe.hasQuality();
    }

    @Override
    public boolean needsMinigame() {
        Optional<ForgingRecipe> recipeOptional = getCurrentRecipe();
        if (recipeOptional.isEmpty())
            return false;

        ForgingRecipe recipe = recipeOptional.get();

        // Only set quality if recipe supports it
        return !recipe.hasQuality() && recipe.needsMinigame();
    }

    public IItemHandlerModifiable getItemHandler() {
        return itemHandler;
    }

    public BlockPos getPos(ServerPlayer serverPlayer) {
        UUID playerUUID = serverPlayer.getUUID();
        for (Map.Entry<BlockPos, UUID> entry : occupiedAnvils.entrySet()) {
            if (entry.getValue().equals(playerUUID)) {
                return entry.getKey();
            }
        }
        return null; // Not found
    }

    @Override
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    @Override
    public boolean isMinigameOn() {
        return minigameOn;
    }

    @Override
    public void setMinigameOn(boolean value) {
        this.minigameOn = value;
        setChanged(); // mark dirty for save
    }

    /**
     * True if a minigame craft completed very recently (same tick).
     */
    public boolean justCrafted(long currentTick) {
        return lastCraftTick >= 0 && currentTick - lastCraftTick <= 2;
    }

    // Not the happiest with this due to constantly checking if it's open etc.,
// maybe figure smth out :)
    public void tickHeatedIngredients(Level level, BlockPos pos, BlockState state) {
        if (!this.hasHeatedItems || level.isClientSide)
            return;
        if (level.getGameTime() % 20 != 0)
            return;
        if (getViewerCount(level, pos) > 0)
            return;

        boolean hasHeatedItems = false;

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = itemHandler.getStackInSlot(slot);
            if (stack.isEmpty())
                continue;

            if (HeatedItem.isHeated(stack)) {
                hasHeatedItems = true;

                if (HeatedItem.handleCoolingContainer(this.itemHandler, slot, level)) {
                    this.setChanged();
                    level.sendBlockUpdated(pos, state, state, 3);
                }
            }
        }

        this.hasHeatedItems = hasHeatedItems;
    }

    private int getViewerCount(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(8.0))
                .stream()
                .filter(p -> p.containerMenu instanceof AbstractSmithingAnvilMenu menu && menu.blockEntity == this)
                .mapToInt(p -> 1).sum();
    }

    @Override
    public int getContainerSize() {
        return this.itemHandler.getSlots();
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack stack = itemHandler.getStackInSlot(i);
            if (!stack.isEmpty()) {
                return false;
            }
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
        // Extract the entire stack regardless of amount
        ItemStack stack = itemHandler.getStackInSlot(slot).copy();
        itemHandler.setStackInSlot(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        itemHandler.setStackInSlot(slot, stack);

        if (!stack.isEmpty() && HeatedItem.isHeated(stack)) {
            this.hasHeatedItems = true;
        }
    }

    @Override
    public boolean stillValid(Player player) {
        // Standard check: player must be no farther than 8 blocks
        if (this.level == null)
            return false;
        return player.distanceToSqr(
                this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 0.5,
                this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            itemHandler.setStackInSlot(i, ItemStack.EMPTY);
        }

        this.hasHeatedItems = false;
    }

    public AnvilTier getAnvilTier() {
        return anvilTier;
    }
}
