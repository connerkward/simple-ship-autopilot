package io.github.connerkward.boatautopilot;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Create: Simple Ship Autopilot. Steers Create Aeronautics / Sable ships (physics sub-levels) by driving their Create Simulated
 * Steering Wheel from the Navigation Table's target (a map marker, compass, lodestone...), a compass heading, or coordinates.
 * Server side only: no blocks, items or packets.
 */
@Mod(BoatAutopilot.MOD_ID)
public final class BoatAutopilot {
    public static final String MOD_ID = "tradewind_boat_autopilot";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    public BoatAutopilot(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, BoatAutopilotConfig.SPEC);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> AutopilotCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel sl) ShipAutopilot.tickLevel(sl);
        });
        LOG.info("[{}] loaded", MOD_ID);
    }
}
