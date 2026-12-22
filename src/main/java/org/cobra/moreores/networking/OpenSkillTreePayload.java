package org.cobra.moreores.networking;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.cobra.moreores.MoreOresModInitializer;
import org.cobra.moreores.client.gui.screen.SkillTreeScreenHandler;
import org.cobra.moreores.core.SkillManager;

public record OpenSkillTreePayload() implements CustomPayload {

    public static final Id<OpenSkillTreePayload> ID =
            new Id<>(MoreOresModInitializer.id("open_skill_tree_payload"));
    public static final PacketCodec<RegistryByteBuf, OpenSkillTreePayload> PACKET_CODEC =
            PacketCodec.unit(new OpenSkillTreePayload());

    public void handle(ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();

        context.server().execute(() -> {
            player.openHandledScreen(new NamedScreenHandlerFactory() {

                @Override
                public Text getDisplayName() {
                    return Text.literal("Skill Tree");
                }

                @Override
                public net.minecraft.screen.ScreenHandler createMenu(
                        int syncId,
                        net.minecraft.entity.player.PlayerInventory inventory,
                        net.minecraft.entity.player.PlayerEntity playerEntity
                ) {
                    return new SkillTreeScreenHandler(syncId, inventory);
                }
            });

            SkillManager.sendSkillState(player);
        });
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
