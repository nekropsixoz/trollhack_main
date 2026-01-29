package sweetie.evaware.api.utils.rotation.rotations;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import sweetie.evaware.api.utils.math.MathUtil;
import sweetie.evaware.api.utils.rotation.RotationUtil;
import sweetie.evaware.api.utils.rotation.manager.Rotation;
import sweetie.evaware.api.utils.rotation.manager.RotationMode;
import sweetie.evaware.client.features.modules.combat.AuraModule;


public class SlothRotation extends RotationMode {
    private final AuraModule aura = AuraModule.getInstance();

    public SlothRotation() {
        super("Sloth");
    }

    @Override
    public Rotation process(Rotation currentRotation, Rotation targetRotation, Vec3d vec3d, Entity entity) {
        Rotation angleDelta = RotationUtil.calculateDelta(currentRotation, targetRotation);
        float yawDelta = angleDelta.getYaw();
        float pitchDelta = angleDelta.getPitch();

        boolean canAttack = aura.combatExecutor.combatManager().canAttack();

        float distanceToTarget = 0;
        if (entity != null) {
            distanceToTarget = mc.player.distanceTo(entity);
        }

        float baseSpeed = canAttack ? 0.87f : 0.56f;

        if (distanceToTarget > 0 && distanceToTarget < 0.66f) {
            float closeRangeSpeed = MathHelper.clamp(distanceToTarget / 1.5f * 0.35f, 0.1f, 0.6f);
            baseSpeed = canAttack ? 0.85f : Math.min(baseSpeed, closeRangeSpeed);
        }

        float rotationDifference = (float) Math.hypot(Math.abs(yawDelta), Math.abs(pitchDelta));
        float lineYaw = (Math.abs(yawDelta / rotationDifference) * 180);
        float linePitch = (Math.abs(pitchDelta / rotationDifference) * 180);

        float jitterYaw = canAttack ? 0 : (float) (MathUtil.randomInRange(18, 27) * Math.sin(System.currentTimeMillis() / 50.0));
        float jitterPitch = canAttack ? 0 : (float) (MathUtil.randomInRange(15, 22) * Math.sin(System.currentTimeMillis() / 13.0));

        if (aura.target == null && aura.combatExecutor.combatManager().clickScheduler().hasTicksElapsedSinceLastClick(20)) {
            baseSpeed = 0.35f;
            jitterYaw = 0;
            jitterPitch = 0;
        }

        float moveYaw = MathHelper.clamp(yawDelta, -lineYaw, lineYaw);
        float movePitch = MathHelper.clamp(pitchDelta, -linePitch, linePitch);

        float newYaw = MathUtil.interpolate(currentRotation.getYaw(), currentRotation.getYaw() + moveYaw, baseSpeed) + jitterYaw;
        float newPitch = MathUtil.interpolate(currentRotation.getPitch(), currentRotation.getPitch() + movePitch, baseSpeed) + jitterPitch;

        return new Rotation(newYaw, newPitch);
    }

}
