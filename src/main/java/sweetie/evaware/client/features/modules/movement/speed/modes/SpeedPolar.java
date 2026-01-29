package sweetie.evaware.client.features.modules.movement.speed.modes;

import sweetie.evaware.api.system.client.TimerManager;
import sweetie.evaware.api.utils.player.MoveUtil;
import sweetie.evaware.api.utils.task.TaskPriority;
import sweetie.evaware.client.features.modules.movement.speed.SpeedMode;
import sweetie.evaware.client.features.modules.movement.speed.SpeedModule;

import java.util.function.Supplier;

public class SpeedPolar extends SpeedMode {
    @Override
    public String getName() {
        return "Polar";
    }

    public SpeedPolar(Supplier<Boolean> condition) {
        // No additional settings needed for this mode
    }

    @Override
    public void onUpdate() {
        if (MoveUtil.isMoving()) {
            if (mc.player.isOnGround()) {
                // Prevent automatic jumping
                // mc.options.jumpKey.setPressed(false); // This line commented out as it's not available
                mc.player.jump();
            }
            
            float timerSpeed = 1.0f;
            
            if (!mc.player.isOnGround() && mc.player.fallDistance <= 0.1) {
                timerSpeed = 1.4f;
            } else if (mc.player.fallDistance > 0.1 && mc.player.fallDistance < 1.3) {
                timerSpeed = 0.7f;
            } else if (mc.player.fallDistance >= 1.3) {
                timerSpeed = 1.0f;
            }
            
            TimerManager.getInstance().addTimer(timerSpeed, TaskPriority.HIGH, SpeedModule.getInstance(), 1);
        }
    }

    @Override
    public void onDisable() {
        TimerManager.getInstance().addTimer(1.0f, TaskPriority.HIGH, SpeedModule.getInstance(), 1);
        super.onDisable();
    }
}