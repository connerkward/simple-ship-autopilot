package io.github.connerkward.boatautopilot;

import io.github.connerkward.boatautopilot.net.AutopilotCancelPayload;
import io.github.connerkward.boatautopilot.net.AutopilotCoursePayload;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Create: Simple Boat Autopilot. {@code /autopilot} holds a Small Ships hull on a straight course so the crew can leave the
 * helm. Split out of smallships-atmospherics (MM-D514); needs only Small Ships. No blocks or items: the course lives in a data
 * attachment on the ship, plus two packets for the player-at-the-helm case.
 */
@Mod(BoatAutopilot.MOD_ID)
public final class BoatAutopilot {
    public static final String MOD_ID = "tradewind_boat_autopilot";
    /** Namespaces the attachment (and config) had (ss_atmos before MM-D517) while this code lived in smallships-atmospherics 0.1.x. */
    public static final String[] OLD_NAMESPACES = {"tradewind_small_ships_wind", "ss_atmos"};
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    /** Autopilot course persisted on the ship entity (MM-184 / MM-D466). Present only while engaged. */
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);
    public static final Supplier<AttachmentType<CompoundTag>> AUTOPILOT_DATA = ATTACHMENTS.register("autopilot",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).build());

    public BoatAutopilot(IEventBus modBus, ModContainer container) {
        // Ships saved under smallships-atmospherics 0.1.x carry the course as tradewind_small_ships_wind:autopilot (ss_atmos:autopilot before the id rename).
        // Alias it so those saves keep their course. (Resolves only while no loaded mod still registers the old id.)
        for (String old : OLD_NAMESPACES)
            ATTACHMENTS.addAlias(ResourceLocation.fromNamespaceAndPath(old, "autopilot"),
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "autopilot"));
        ATTACHMENTS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, BoatAutopilotConfig.SPEC);
        modBus.addListener(BoatAutopilot::registerPayloads);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> AutopilotCommands.register(e.getDispatcher()));
        LOG.info("[tradewind_boat_autopilot] loaded");
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent e) {
        var reg = e.registrar("1");
        reg.playToClient(AutopilotCoursePayload.TYPE, AutopilotCoursePayload.CODEC, AutopilotCoursePayload::handle);
        reg.playToServer(AutopilotCancelPayload.TYPE, AutopilotCancelPayload.CODEC, AutopilotCancelPayload::handle);
    }
}
