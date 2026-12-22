package org.cobra.moreores.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.entity.EntityRendererFactories;
import org.cobra.moreores.block.ModBlocks;
import org.cobra.moreores.block.entity.ModBlockEntityType;
import org.cobra.moreores.client.gui.screen.*;
import org.cobra.moreores.client.render.block.entity.GemCrystallizerBlockEntityRenderer;
import org.cobra.moreores.client.render.block.entity.GemPurifierBlockEntityRenderer;
import org.cobra.moreores.client.render.item.entity.GemArrowEntityRenderer;
import org.cobra.moreores.client.render.item.model.GemArrowEntityModel;
import org.cobra.moreores.entity.ModEntityTypes;
import org.cobra.moreores.networking.ModS2CNetworks;
import org.cobra.moreores.client.ModKeyMappings;
import org.cobra.moreores.networking.OpenSkillTreePayload;

public class MoreOresClientModInitializer implements ClientModInitializer {
    @Override
    public void onInitializeClient() {

        ModS2CNetworks.registerClientS2C();
        NotificationClient.initialize();
        ModKeyMappings.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (ModKeyMappings.SKILL_TREE_KEY.wasPressed()) ClientPlayNetworking.send(new OpenSkillTreePayload());
        });

        BlockRenderLayerMap.putBlock(ModBlocks.GEM_PURIFIER_BLOCK, BlockRenderLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(ModBlocks.GEM_CRYSTALLIZER_BLOCK, BlockRenderLayer.TRANSLUCENT);

        HandledScreens.register(ModScreenHandlerType.GEM_PURIFIER, GemPurifierScreen::new);
        HandledScreens.register(ModScreenHandlerType.GEM_CRYSTALLIZER, GemCrystallizerScreen::new);
        HandledScreens.register(ModScreenHandlerType.SKILL_TREE, SkillTreeScreen::new);

        BlockEntityRendererFactories.register(ModBlockEntityType.GEM_PURIFIER, GemPurifierBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntityType.GEM_CRYSTALLIZER, GemCrystallizerBlockEntityRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(GemArrowEntityModel.ARROW, GemArrowEntityModel::getTexturedModelData);
        EntityRendererFactories.register(ModEntityTypes.GEM_ARROW, GemArrowEntityRenderer::new);
    }
}
