package net.stirdrem.overgeared.event;

import net.stirdrem.overgeared.datapack.quality_attribute.QualityAttributeSettings;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.block.entity.AbstractSmithingAnvilBlockEntity;
import net.stirdrem.overgeared.client.AnvilMinigameEvents;
import net.stirdrem.overgeared.client.ClientAnvilMinigameData;
import net.stirdrem.overgeared.compat.valkyrienskies.ValkyrienSkiesCompat;
import net.stirdrem.overgeared.datapack.QualityAttributeReloadListener;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityAttributeDefinition;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityTarget;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityValue;
import net.stirdrem.overgeared.item.ModItems;
import net.stirdrem.overgeared.networking.ModMessages;
import net.stirdrem.overgeared.networking.packet.OnlyResetMinigameS2CPacket;
import net.stirdrem.overgeared.networking.packet.ResetMinigameS2CPacket;
import net.stirdrem.overgeared.util.ModTags;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static net.stirdrem.overgeared.util.BrokenHelper.isBroken;

@Mod.EventBusSubscriber(modid = Overgeared.MOD_ID)
public class ModEvents {
    private static final int HEATED_ITEM_CHECK_INTERVAL = 20; // 1 second

    //private static final Map<UUID, Integer> playerTimeoutCounters = new HashMap<>();


    private static int serverTick = 0;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        serverTick++;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.side == LogicalSide.CLIENT) return;

        ServerPlayer player = (ServerPlayer) event.player; // Safe cast

        if (serverTick % HEATED_ITEM_CHECK_INTERVAL != 0) return;

        Level level = player.level();
        handleAnvilDistance(player, level);

    }

    private static void handleAnvilDistance(ServerPlayer player, Level level) {
        if (ModList.get().isLoaded("valkyrienskies")) {
            if (level instanceof ServerLevel serverLevel) {
                if (AnvilMinigameEvents.hasAnvilPosition(player.getUUID())) {
                    BlockPos anvilPos = AnvilMinigameEvents.getAnvilPos(player.getUUID());
                    BlockEntity be = serverLevel.getBlockEntity(anvilPos);

                    if (be instanceof AbstractSmithingAnvilBlockEntity) {
                        Vec3 anvilWorldPos = ValkyrienSkiesCompat.getActualWorldPos(serverLevel, anvilPos);
                        Vec3 playerWorldPos = player.position();

                        double distSq = playerWorldPos.distanceToSqr(anvilWorldPos);
                        int maxDist = Overgeared.getConfig().MAX_ANVIL_DISTANCE();

                        if (distSq > (double) maxDist * maxDist) {
                            resetMinigameForPlayer(player);
                        }
                    }
                }
            }
            return;
        }

        // Fallback: vanilla behavior when Valkyrien Skies is not loaded
        if (AnvilMinigameEvents.hasAnvilPosition(player.getUUID())) {
            BlockPos anvilPos = AnvilMinigameEvents.getAnvilPos(player.getUUID());
            BlockEntity be = level.getBlockEntity(anvilPos);
            if (be instanceof AbstractSmithingAnvilBlockEntity) {
                double distSq = player.blockPosition().distSqr(anvilPos);
                int maxDist = Overgeared.getConfig().MAX_ANVIL_DISTANCE();
                if (distSq > (double) maxDist * maxDist) {
                    resetMinigameForPlayer(player);
                }
            }
        }
    }


    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (isBroken(stack)) return;

        if (!stack.hasTag()) return;
        String quality = stack.getTag().getString("ForgingQuality");
        if (quality.isEmpty()) return;

        for (QualityAttributeDefinition def :
                QualityAttributeReloadListener.INSTANCE.getAll()) {

            if (!matches(stack, def.targets())) continue;

            QualityAttributeSettings settings = QualityAttributeSettings.current();
            if (settings.skips(def.attribute())) continue;
            QualityValue value = def.qualities().get(quality);
            if (value == null || value.amount() == 0) continue;
            Attribute attribute = ForgeRegistries.ATTRIBUTES
                    .getValue(def.attribute());
            if (attribute == null) continue;
            modifyAttribute(event, attribute, value.amount() * settings.multiplier(), value.operation(), quality);
        }
    }

    public static boolean matches(ItemStack stack, List<QualityTarget> targets) {
        Item item = stack.getItem();

        for (QualityTarget target : targets) {
            switch (target.type()) {
                case WEAPON -> {
                    if (item instanceof TieredItem ||
                            item instanceof ProjectileWeaponItem) {
                        return true;
                    }
                }

                case ARMOR -> {
                    if (item instanceof ArmorItem) {
                        return true;
                    }
                }

                case ITEM -> {
                    ResourceLocation itemId =
                            ForgeRegistries.ITEMS.getKey(item);
                    if (itemId != null && itemId.equals(target.id())) {
                        return true;
                    }
                }

                case ITEM_TAG -> {
                    if (target.id() == null) break;

                    TagKey<Item> itemtag = TagKey.create(
                            Registries.ITEM,
                            target.id()
                    );
                    String stackTags = stack.getTags()
                            .map(tag -> tag.location().toString())
                            .collect(Collectors.joining(", "));

                    if (stack.is(itemtag)) {
                        return true;
                    }
                }
                case ITEM_ALL -> {
                    return true;
                }
            }
        }
        return false;
    }

    private static void modifyAttribute(ItemAttributeModifierEvent event, Attribute attribute, double bonus, AttributeModifier.Operation operation, String quality) {
        Multimap<Attribute, AttributeModifier> originalModifiers = event.getModifiers();

        if (!originalModifiers.containsKey(attribute)) return;

        List<AttributeModifier> modifiers = List.copyOf(originalModifiers.get(attribute));

        for (AttributeModifier modifier : modifiers) {

            if (operation == AttributeModifier.Operation.ADDITION) event.removeModifier(attribute, modifier);
            event.addModifier(attribute, createModifiedAttribute(modifier, bonus, operation, quality));
        }
    }

    public static AttributeModifier createModifiedAttribute(AttributeModifier original,
                                                            double bonus,
                                                            AttributeModifier.Operation operation,
                                                            String quality) {

        UUID id;
        String key = original.getId() + "_overgeared_" + quality + "_" + operation + bonus;
        double amount;

        if (operation == AttributeModifier.Operation.ADDITION) {
            amount = original.getAmount() + bonus;
            id = original.getId();
        } else {
            amount = bonus;
            id = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
        }

        return new AttributeModifier(
                id,
                "Overgeared",
                amount,
                operation
        );
    }

    @SubscribeEvent
    public static void onPlayerJoinWorld(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Reset minigame state when joining any world
            resetMinigameForPlayer(player);

            // Start timeout counter if needed
            //startTimeoutCounter(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerDisconnect(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            resetMinigameForPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            resetMinigameForPlayer(player);
            //startTimeoutCounter(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();

        // Iterate over all players and reset their minigame
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            resetMinigameForPlayer(player);
        }

        // Optional: Log for debugging
        Overgeared.LOGGER.info("Reset all minigames on server stop.");
    }

    public static void resetMinigameForPlayer(ServerPlayer player) {
        if (player == null) return;
        UUID playerId = player.getUUID();
        ModMessages.sendToPlayer(new OnlyResetMinigameS2CPacket(), player);
        String blueprintQuality = ForgingQuality.PERFECT.getDisplayName();
        if (ClientAnvilMinigameData.playerAnvilPositions.containsKey(player.getUUID())) {
            BlockPos anvilPos = ClientAnvilMinigameData.playerAnvilPositions.get(player.getUUID());
            BlockEntity be = player.level().getBlockEntity(anvilPos);

            // Only execute on server side
            if (be instanceof AbstractSmithingAnvilBlockEntity anvil) {
                anvil.setProgress(0);
                anvil.setChanged();
                anvil.setMinigameOn(false);

                // Send reset packet to the specific player
                ModMessages.sendToPlayer(new ResetMinigameS2CPacket(anvilPos), player);
                ModItemInteractEvents.releaseAnvil(player, anvilPos);
                ClientAnvilMinigameData.playerAnvilPositions.remove(playerId);
                ClientAnvilMinigameData.playerMinigameVisibility.remove(playerId);
                Block block = player.level().getBlockState(anvilPos).getBlock();
                blueprintQuality = anvil.minigameQuality();
                /*if (block instanceof AbstractSmithingAnvilNew anvilNew) {
                    anvilNew.setMinigameOn(false);
                }*/
            }


        }

        AnvilMinigameEvents.reset(blueprintQuality);
        //playerTimeoutCounters.remove(player.getUUID());
    }

    public static void resetMinigameForPlayer(ServerPlayer player, BlockPos anvilPos) {
        // Only execute on server side
        if (player == null) return;
        ModMessages.sendToPlayer(new OnlyResetMinigameS2CPacket(), player);
        BlockEntity be = player.level().getBlockEntity(anvilPos);
        String quality = "perfect";
        if (be instanceof AbstractSmithingAnvilBlockEntity anvil) {
            anvil.setProgress(0);
            anvil.setChanged();
            anvil.setMinigameOn(false);
            quality = anvil.minigameQuality();
        }
        AnvilMinigameEvents.reset(quality);
        Block block = player.level().getBlockState(anvilPos).getBlock();

        // Send reset packet to the specific player
        //ModMessages.sendToPlayer(new ResetMinigameS2CPacket(anvilPos), player);
        ClientAnvilMinigameData.playerAnvilPositions.remove(player.getUUID());
        ClientAnvilMinigameData.playerMinigameVisibility.remove(player.getUUID());
    }

    // In ModEvents.java
    // In ModEvents.java
    public static void resetMinigameForAnvil(Level level, BlockPos anvilPos) {
        // Only execute on server side
        String quality = "perfect";
        // Reset the anvil block entity
        BlockEntity be = level.getBlockEntity(anvilPos);
        if (be instanceof AbstractSmithingAnvilBlockEntity anvil) {
            anvil.setProgress(0);
            anvil.setChanged();
            anvil.setMinigameOn(false);
            anvil.clearOwner(); // Clear ownership from the anvil itself
            quality = anvil.minigameQuality();
        }

        AnvilMinigameEvents.reset(quality);
        // Find the specific player using this anvil and reset only them
        if (level instanceof ServerLevel serverLevel) {

            for (ServerPlayer player : serverLevel.getServer().getPlayerList().getPlayers()) {
                UUID playerId = player.getUUID();
                ModMessages.sendToPlayer(new ResetMinigameS2CPacket(anvilPos), player);
                if (ClientAnvilMinigameData.playerAnvilPositions.getOrDefault(playerId, BlockPos.ZERO).equals(anvilPos)) {
                    // Send reset packet only to this specific player

                    // Clear server-side tracking for this player
                    ClientAnvilMinigameData.playerAnvilPositions.remove(playerId);
                    ClientAnvilMinigameData.playerMinigameVisibility.remove(playerId);
                    break; // Only reset the first player found (should only be one)
                }
            }
        }
    }


    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();
        int insertOffset = 1;


        // Add Forging Quality
        if (stack.hasTag() && stack.getTag().contains("ForgingQuality")) {
            String quality = stack.getTag().getString("ForgingQuality");
            Component qualityComponent = switch (quality) {
                case "poor" -> Component.translatable("tooltip.overgeared.poor").withStyle(ChatFormatting.RED);
                case "well" -> Component.translatable("tooltip.overgeared.well").withStyle(ChatFormatting.YELLOW);
                case "expert" -> Component.translatable("tooltip.overgeared.expert").withStyle(ChatFormatting.BLUE);
                case "perfect" -> Component.translatable("tooltip.overgeared.perfect").withStyle(ChatFormatting.GOLD);
                case "master" ->
                        Component.translatable("tooltip.overgeared.master").withStyle(ChatFormatting.LIGHT_PURPLE);
                default -> null;
            };
            if (qualityComponent != null) {
                tooltip.add(insertOffset++, qualityComponent);
            }
        }
        if (isBroken(stack) && Overgeared.getConfig().ENABLE_MOD_TOOLTIPS()) {
            tooltip.add(insertOffset++,
                    Component.translatable("tooltip.overgeared.item_broken")
                            .withStyle(ChatFormatting.RED)
            );
        }
        if (stack.hasTag() && stack.getTag().contains("Heated")) {
            tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.heated").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        }
        Component heatTimer = net.stirdrem.overgeared.client.HeatedTooltip.getCooldownLine(stack);
        if (heatTimer != null) {
            tooltip.add(insertOffset++, heatTimer);
        }
        // Add Polish status
        if (stack.hasTag() && stack.getTag().contains("Polished")) {
            boolean isPolished = stack.getTag().getBoolean("Polished");
            Component polishComponent = isPolished
                    ? Component.translatable("tooltip.overgeared.polished").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC)
                    : Component.translatable("tooltip.overgeared.unpolished").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC);
            tooltip.add(insertOffset++, polishComponent);
        }
        if (stack.hasTag() && stack.getTag().contains("failedResult")) {
            tooltip.add(insertOffset, Component.translatable("tooltip.overgeared.failedResult")
                    .withStyle(ChatFormatting.RED));
        }


        // Smithing Hammer special tooltip
        if (stack.is(ModTags.Items.SMITHING_HAMMERS)) {
            if (!Screen.hasShiftDown()) {
                tooltip.add(insertOffset, Component.translatable("tooltip.overgeared.smithing_hammer.hold_shift")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            } else {
                tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.smithing_hammer.advanced_tooltip.line1")
                        .withStyle(ChatFormatting.GRAY));
                tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.smithing_hammer.advanced_tooltip.line2")
                        .withStyle(ChatFormatting.GRAY));
                if (Overgeared.getConfig().ENABLE_STONE_TO_ANVIL())
                    tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.smithing_hammer.advanced_tooltip.line3")
                            .withStyle(ChatFormatting.GRAY));
                if (Overgeared.getConfig().ENABLE_ANVIL_TO_SMITHING())
                    tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.smithing_hammer.advanced_tooltip.line4")
                            .withStyle(ChatFormatting.GRAY));
            }
        }

        if (stack.is(Items.POTION) && Overgeared.getConfig().TIPPING_TOGGLE()) {
            CompoundTag tag = stack.getTag();
            int maxUses = Overgeared.getConfig().MAX_POTION_TIPPING_USE();
            int used = 0;

            if (tag != null && tag.contains("TippedUsed", Tag.TAG_INT)) {
                used = tag.getInt("TippedUsed");
            }

            int left = Math.max(0, maxUses - used);
            //PotionUtils.addPotionTooltip(stack, tooltip, 1 - (float) used / Overgeared.getConfig().MAX_POTION_TIPPING_USE());
            tooltip.add(Component.translatable("tooltip.overgeared.potion_uses", left, maxUses).withStyle(ChatFormatting.GRAY));

        }
        if (!Overgeared.getConfig().ENABLE_MOD_TOOLTIPS()) return;

        if (stack.is(Items.FLINT) && Overgeared.getConfig().GET_ROCK_USING_FLINT()) {
            tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.flint_flavor")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (stack.is(ModItems.DIAMOND_SHARD.get())) {
            tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.diamond_shard")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (stack.is(ModItems.STONE_HAMMER_HEAD.get())) {
            tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.stone_hammer_head")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (stack.is(ModTags.Items.KNAPPABLE)) {
            tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.knappable").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (stack.is(ModTags.Items.HEATED_METALS)) {
            tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.heatedingots.tooltip")
                    .withStyle(ChatFormatting.RED));
        }

      /*  if (stack.is(ModTags.Items.HEATABLE_METALS)) {
            tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.heatablemetals.tooltip")
                    .withStyle(ChatFormatting.GRAY));
        }*/

        if (stack.is(ModTags.Items.HOT_ITEMS)) {
            tooltip.add(insertOffset++, Component.translatable("tooltip.overgeared.hotitems.tooltip")
                    .withStyle(ChatFormatting.RED));
        }

        /*if (stack.is(ModTags.Items.GRINDABLE)) {
            tooltip.add(insertOffset, Component.translatable("tooltip.overgeared.grindable")
                    .withStyle(ChatFormatting.GRAY));
        }*/

        if (stack.hasTag() && stack.getTag().contains("Creator")) {
            String creatorName = stack.getTag().getString("Creator");
            Component creatorComponent = Component.translatable("tooltip.overgeared.made_by")
                    .append(" ")
                    .append(creatorName)
                    .withStyle(ChatFormatting.GRAY);
            tooltip.add(insertOffset++, creatorComponent);

        }
    }

    @SubscribeEvent
    public static void onHammerDestroyed(PlayerDestroyItemEvent event) {
        ItemStack stack = event.getOriginal();
        if (!(stack.is(ModTags.Items.SMITHING_HAMMERS))) return;

        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        if (AnvilMinigameEvents.isIsVisible() && AnvilMinigameEvents.hasAnvilPosition(player.getUUID())) {
            BlockPos pos = AnvilMinigameEvents.getAnvilPos(player.getUUID());
            if (pos != null) {
                resetMinigameForPlayer(serverPlayer);
            }
        }
    }

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {

        // Wrap vanilla trades with quality
        if (event.getType() == VillagerProfession.WEAPONSMITH
                || event.getType() == VillagerProfession.TOOLSMITH
                || event.getType() == VillagerProfession.ARMORER) {

            for (int level = 1; level <= 5; level++) {
                List<VillagerTrades.ItemListing> trades = event.getTrades().get(level);
                for (int i = 0; i < trades.size(); i++) {
                    VillagerTrades.ItemListing original = trades.get(i);

                    int finalLevel = level;
                    trades.set(i, (entity, random) -> {
                        MerchantOffer offer = original.getOffer(entity, random);
                        if (offer == null) return null;

                        ItemStack result = offer.getResult();

                        if (isStoneTool(result)) {
                            return offer;
                        }

                        return new QualityWrappedTrade(original, finalLevel)
                                .getOffer(entity, random);
                    });
                }
            }
            event.getTrades().get(1).add(new SteelEmeraldTrade(true));   // 1 steel → 2 emerald
            event.getTrades().get(1).add(new SteelEmeraldTrade(false));  // 2 steel → 1 emerald
        }

        // Add profession-specific forged trades
        if (event.getType() == VillagerProfession.WEAPONSMITH) {
            addForgedTrades(event, WEAPONSMITH_ITEMS());
        }

        if (event.getType() == VillagerProfession.TOOLSMITH) {
            addForgedTrades(event, TOOLSMITH_ITEMS());
        }

        if (event.getType() == VillagerProfession.ARMORER) {
            addForgedTrades(event, ARMORER_ITEMS());
        }
    }

    @SubscribeEvent
    public static void onWanderingTraderTrades(WandererTradesEvent event) {

        // Regular wandering trader trades
        event.getGenericTrades().add(
                new BlueprintWanderingTrade(
                        new ItemStack(ModItems.BLUEPRINT.get()),
                        1,    // max uses
                        5     // trader XP
                )
        );

        // Optional: Rare trade pool (appears less often)
        event.getRareTrades().add(
                new BlueprintWanderingTrade(
                        new ItemStack(ModItems.BLUEPRINT.get()),
                        1,
                        10
                )
        );
    }

    private static boolean isStoneTool(ItemStack stack) {
        if (stack.isEmpty()) return false;

        Item item = stack.getItem();

        return item == Items.STONE_SWORD
                || item == Items.STONE_PICKAXE
                || item == Items.STONE_AXE
                || item == Items.STONE_SHOVEL
                || item == Items.STONE_HOE;
    }

    private static List<Item> WEAPONSMITH_ITEMS() {
        return List.of(
                // ---- Sword Blades ----
                ModItems.IRON_SWORD_BLADE.get(),
                ModItems.GOLDEN_SWORD_BLADE.get(),
                ModItems.STEEL_SWORD_BLADE.get(),
                ModItems.COPPER_SWORD_BLADE.get(),

                // ---- Finished Weapons ----
                ModItems.COPPER_SWORD.get(),
                ModItems.STEEL_SWORD.get()
        );
    }

    private static List<Item> TOOLSMITH_ITEMS() {
        return List.of(
                // ---- Pickaxe Heads ----
                ModItems.IRON_PICKAXE_HEAD.get(),
                ModItems.GOLDEN_PICKAXE_HEAD.get(),
                ModItems.STEEL_PICKAXE_HEAD.get(),
                ModItems.COPPER_PICKAXE_HEAD.get(),

                // ---- Axe Heads ----
                ModItems.IRON_AXE_HEAD.get(),
                ModItems.GOLDEN_AXE_HEAD.get(),
                ModItems.STEEL_AXE_HEAD.get(),
                ModItems.COPPER_AXE_HEAD.get(),

                // ---- Shovel Heads ----
                ModItems.IRON_SHOVEL_HEAD.get(),
                ModItems.GOLDEN_SHOVEL_HEAD.get(),
                ModItems.STEEL_SHOVEL_HEAD.get(),
                ModItems.COPPER_SHOVEL_HEAD.get(),

                // ---- Hoe Heads ----
                ModItems.IRON_HOE_HEAD.get(),
                ModItems.GOLDEN_HOE_HEAD.get(),
                ModItems.STEEL_HOE_HEAD.get(),
                ModItems.COPPER_HOE_HEAD.get(),

                // ---- Finished Tools ----
                ModItems.COPPER_PICKAXE.get(),
                ModItems.COPPER_AXE.get(),
                ModItems.COPPER_SHOVEL.get(),
                ModItems.COPPER_HOE.get(),

                ModItems.STEEL_PICKAXE.get(),
                ModItems.STEEL_AXE.get(),
                ModItems.STEEL_SHOVEL.get(),
                ModItems.STEEL_HOE.get()
        );
    }

    private static List<Item> ARMORER_ITEMS() {
        return List.of(
                ModItems.COPPER_HELMET.get(),
                ModItems.COPPER_CHESTPLATE.get(),
                ModItems.COPPER_LEGGINGS.get(),
                ModItems.COPPER_BOOTS.get(),

                ModItems.STEEL_HELMET.get(),
                ModItems.STEEL_CHESTPLATE.get(),
                ModItems.STEEL_LEGGINGS.get(),
                ModItems.STEEL_BOOTS.get()
        );
    }

    private static void addForgedTrades(
            VillagerTradesEvent event,
            List<Item> items
    ) {
        for (Item item : items) {
            String id = BuiltInRegistries.ITEM.getKey(item).getPath();

            int level;
            int maxUses;
            int xp;

            if (id.startsWith("copper_")) {
                level = 1;
                maxUses = 12;
                xp = 2;
            } else if (id.startsWith("iron_") || id.startsWith("golden_")) {
                level = 2;
                maxUses = 10;
                xp = 5;
            } else { // steel
                level = 3;
                maxUses = 6;
                xp = 10;
            }

            // Base forged trade
            VillagerTrades.ItemListing baseTrade =
                    new ForgedItemTrade(item, level, maxUses, xp);

            // Wrap it with quality logic
            VillagerTrades.ItemListing wrappedTrade =
                    new QualityWrappedTrade(baseTrade, level);

            event.getTrades().get(level).add(wrappedTrade);
        }
    }


}
