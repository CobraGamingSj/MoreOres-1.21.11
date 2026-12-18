package org.cobra.moreores.util;

import net.fabricmc.fabric.api.loot.v3.FabricLootTableBuilder;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import org.cobra.moreores.MoreOresModInitializer;
import org.cobra.moreores.item.ModItems;

public class VanillaLootTableModifier {
    private static final RegistryKey<LootTable> JUNGLE_PYRAMID_KEY = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla("chests/jungle_temple"));
    private static final RegistryKey<LootTable> ABANDONED_MINESHAFT_KEY = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla("chests/abandoned_mineshaft"));
    private static final RegistryKey<LootTable> PLAINS_VILLAGE_TOOLSMITH_KEY = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla("chests/village/village_toolsmith"));
    private static final RegistryKey<LootTable> ELDER_GUARDIAN_KEY = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla("entities/elder_guardian"));

    public static void modifyVanillaLoot(RegistryKey<LootTable> key, FabricLootTableBuilder tableBuilder,
                                         LootTableSource source, RegistryEntryLookup.RegistryLookup provider) {
        if (JUNGLE_PYRAMID_KEY.equals(key)) {
            LootPool.Builder poolBuilder = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.5f)) //50% Chances
                    .with(ItemEntry.builder(ModItems.RUBY_UPGRADE_SMITHING_TEMPLATE))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 1.0f)));
            tableBuilder.pool(poolBuilder.build());
        }
        if(ABANDONED_MINESHAFT_KEY.equals(key)) {
            LootPool.Builder poolBuilder = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.1f))
                    .with(ItemEntry.builder(ModItems.RADIANT_UPGRADE_SMITHING_TEMPLATE))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 2.0f)));
            tableBuilder.pool(poolBuilder.build());
        }
        if (ELDER_GUARDIAN_KEY.equals(key)) {
            LootPool.Builder poolBuilder = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.0025f)) //0.25% Chances
                    .with(ItemEntry.builder(ModItems.GUARDIAN_ARMOR_TRIM_SMITHING_TEMPLATE))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 1.0f)));
            tableBuilder.pool(poolBuilder.build());
        }
        if (PLAINS_VILLAGE_TOOLSMITH_KEY.equals(key)) {
            LootPool.Builder poolBuilder = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.05f)) //5% Chances
                    .with(ItemEntry.builder(ModItems.RUBY))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 2.0f)));
            LootPool.Builder poolBuilder2 = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.0015f)) //0.15% Chances
                    .with(ItemEntry.builder(ModItems.RADIANT))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 2.0f)));
            LootPool.Builder poolBuilder3 = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.015f)) //1.5% Chances
                    .with(ItemEntry.builder(ModItems.GREEN_GARNET))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 2.0f)));
            LootPool.Builder poolBuilder4 = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.05f)) //5% Chances
                    .with(ItemEntry.builder(ModItems.SAPPHIRE))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 2.0f)));
            LootPool.Builder poolBuilder5 = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.05f)) //5% Chances
                    .with(ItemEntry.builder(ModItems.TOPAZ))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 2.0f)));
            LootPool.Builder poolBuilder6 = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(0.005f)) //0.5% Chances
                    .with(ItemEntry.builder(ModItems.PYROPE))
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 1.0f)));
            tableBuilder.pool(poolBuilder.build());
            tableBuilder.pool(poolBuilder2.build());
            tableBuilder.pool(poolBuilder3.build());
            tableBuilder.pool(poolBuilder4.build());
            tableBuilder.pool(poolBuilder5.build());
            tableBuilder.pool(poolBuilder6.build());
        }
        MoreOresModInitializer.LOGGER.info("Modifying VanillaLootTables for " + MoreOresModInitializer.MOD_ID + " mod.");
    }
}
