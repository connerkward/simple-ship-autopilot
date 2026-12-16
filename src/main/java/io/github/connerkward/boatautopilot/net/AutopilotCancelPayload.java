package io.github.connerkward.boatautopilot.net;

import com.talhanation.smallships.world.entity.ship.Ship;
import io.github.connerkward.boatautopilot.Autopilot;
import io.github.connerkward.boatautopilot.BoatAutopilot;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Driver's client -> server (MM-D467): A or D was pressed at the helm; the driver takes the wheel back. */
public record AutopilotCancelPayload(int entityId) implements CustomPacketPayload {
    public static final Type<AutopilotCancelPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BoatAutopilot.MOD_ID, "autopilot_cancel"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AutopilotCancelPayload> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.entityId), buf -> new AutopilotCancelPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(AutopilotCancelPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player().level().getEntity(p.entityId) instanceof Ship ship && ship.getDriver() == ctx.player())
                Autopilot.manualInput(ship);
        });
    }
}
