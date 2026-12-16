package io.github.connerkward.boatautopilot.mixin;

import com.talhanation.smallships.world.entity.ship.Ship;
import io.github.connerkward.boatautopilot.Autopilot;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Optional: with Create: Atmospherics 2.1.0 ({@code boatPhysics = true}) a boat nobody rows is handed to a Sable wave body that
 * freezes the helm. A hull under autopilot counts as rowed so Small Ships keeps driving it. Inert (no target class) without
 * Atmospherics. No code dependency on it.
 */
@Pseudo
@Mixin(targets = "com.enzonic.aeronauticswinds.ocean.contact.SableBoats", remap = false)
public abstract class SableBoatsMixin {
    @Inject(method = "rowed(Lnet/minecraft/world/entity/vehicle/Boat;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private static void boatautopilot$autopilotShipsAreRowed(Boat boat, CallbackInfoReturnable<Boolean> cir) {
        if (boat instanceof Ship ship && Autopilot.engaged(ship)) cir.setReturnValue(true);
    }
}
