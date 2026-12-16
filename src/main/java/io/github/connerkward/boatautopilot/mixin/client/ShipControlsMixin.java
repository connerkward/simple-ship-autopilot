package io.github.connerkward.boatautopilot.mixin.client;

import com.talhanation.smallships.world.entity.ship.Ship;
import io.github.connerkward.boatautopilot.AutopilotClient;
import io.github.connerkward.boatautopilot.logic.HelmInput;
import io.github.connerkward.boatautopilot.net.AutopilotCancelPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Autopilot with a player at the helm (MM-D467). The driving client is authoritative for its hull and feeds Small Ships'
 * {@code updateControls(forward, back, left, right, player)} every tick, so this replaces left/right there with the
 * autopilot's course-hold rudder (from the course the server sent). W/S (sail trim) pass through untouched. Pressing A or D
 * passes the raw key through and tells the server to disengage.
 */
@Mixin(value = Ship.class, remap = false)
public abstract class ShipControlsMixin {
    private HelmInput.Result boatautopilot$result(boolean left, boolean right) {
        Ship self = (Ship) (Object) this;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || self.getDriver() != mc.player || !self.level().isClientSide) return null;
        Float yaw = AutopilotClient.yaw(self.getId(), self.level().getGameTime());
        if (yaw == null) return null;
        boolean rawLeft = mc.options.keyLeft.isDown(), rawRight = mc.options.keyRight.isDown();
        return HelmInput.decide(rawLeft, rawRight, self.getYRot(), self.getRotSpeed(), yaw);
    }

    @ModifyVariable(method = "updateControls", at = @At("HEAD"), argsOnly = true, index = 3)
    private boolean boatautopilot$left(boolean left) {
        HelmInput.Result r = boatautopilot$result(left, false);
        return r == null ? left : r.left();
    }

    @ModifyVariable(method = "updateControls", at = @At("HEAD"), argsOnly = true, index = 4)
    private boolean boatautopilot$right(boolean right) {
        HelmInput.Result r = boatautopilot$result(false, right);
        return r == null ? right : r.right();
    }

    @Inject(method = "updateControls", at = @At("HEAD"))
    private void boatautopilot$cancel(boolean a, boolean b, boolean c, boolean d, net.minecraft.world.entity.player.Player p, CallbackInfo ci) {
        HelmInput.Result r = boatautopilot$result(c, d);
        if (r != null && r.manual()) {
            Ship self = (Ship) (Object) this;
            AutopilotClient.clear(self.getId());
            PacketDistributor.sendToServer(new AutopilotCancelPayload(self.getId()));
        }
    }
}
