package org.cobra.moreores.networking;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import org.cobra.moreores.MoreOresModInitializer;
import org.cobra.moreores.client.gui.screen.SkillTreeScreenHandler;

import java.util.List;

public record SkillStatePayload(List<Long> expiresAt) implements CustomPayload {

    public static final Id<SkillStatePayload> ID =
            new Id<>(MoreOresModInitializer.id("skill_state_payload"));
    public static final PacketCodec<RegistryByteBuf, SkillStatePayload> PACKET_CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_LONG.collect(PacketCodecs.toList()),
            SkillStatePayload::expiresAt,
            SkillStatePayload::new
    );

    public void handlePacket(ClientPlayNetworking.Context context) {
        context.client().execute(() -> {
            if (context.player().currentScreenHandler instanceof SkillTreeScreenHandler menu) {
                menu.applySkillExpirations(expiresAt());
            }
        });
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
