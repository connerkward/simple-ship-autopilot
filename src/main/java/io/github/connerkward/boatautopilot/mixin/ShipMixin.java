package io.github.connerkward.boatautopilot.mixin;

import com.talhanation.smallships.world.entity.ship.Ship;
import io.github.connerkward.boatautopilot.Autopilot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Steer an engaged hull before Small Ships' own tick reads the helm inputs (server only). */
@Mixin(value = Ship.class, remap = false)
public abstract class ShipMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void boatautopilot$tick(CallbackInfo ci) {
        Ship self = (Ship) (Object) this;
        if (!self.level().isClientSide) Autopilot.tick(self);
    }
}
