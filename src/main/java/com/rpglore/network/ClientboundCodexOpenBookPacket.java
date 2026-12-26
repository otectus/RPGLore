package com.rpglore.network;

import com.rpglore.RpgLoreMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record ClientboundCodexOpenBookPacket(ItemStack bookStack)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundCodexOpenBookPacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(RpgLoreMod.MODID, "codex_open_book"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundCodexOpenBookPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ItemStack.STREAM_CODEC, ClientboundCodexOpenBookPacket::bookStack,
                    ClientboundCodexOpenBookPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
