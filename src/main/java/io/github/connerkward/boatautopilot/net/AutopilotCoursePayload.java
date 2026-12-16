package io.github.connerkward.boatautopilot.net;

import io.github.connerkward.boatautopilot.AutopilotClient;
import io.github.connerkward.boatautopilot.BoatAutopilot;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> the driver of an autopilot ship (MM-D467): the course to hold (target yaw) or that it is off. The driving client
 * is authoritative for its hull, so it applies the rudder itself from this course (see {@code ShipControlsMixin}).
 */
public record AutopilotCoursePayload(int entityId, boolean engaged, float yaw) implements CustomPacketPayload {
    public static final Type<AutopilotCoursePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BoatAutopilot.MOD_ID, "autopilot_course"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AutopilotCoursePayload> CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeVarInt(p.entityId); buf.writeBoolean(p.engaged); buf.writeFloat(p.yaw); },
            buf -> new AutopilotCoursePayload(buf.readVarInt(), buf.readBoolean(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(AutopilotCoursePayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> AutopilotClient.set(p.entityId, p.engaged, p.yaw, ctx.player().level().getGameTime()));
    }
}
