package sweetie.evaware.client.features.modules.combat;

import lombok.Getter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.util.math.Vector2f;
import net.minecraft.util.math.MathHelper;
import sweetie.evaware.api.event.Listener;
import sweetie.evaware.api.event.EventListener;
import sweetie.evaware.api.event.events.other.RotationUpdateEvent;
import sweetie.evaware.api.event.events.player.world.AttackEvent;
import sweetie.evaware.api.event.events.player.other.UpdateEvent;
import sweetie.evaware.api.module.Category;
import sweetie.evaware.api.module.Module;
import sweetie.evaware.api.module.ModuleRegister;
import sweetie.evaware.api.module.setting.BooleanSetting;
import sweetie.evaware.api.module.setting.ModeSetting;
import sweetie.evaware.api.module.setting.MultiBooleanSetting;
import sweetie.evaware.api.module.setting.SliderSetting;
import sweetie.evaware.api.utils.combat.CombatExecutor;
import sweetie.evaware.api.utils.combat.TargetManager;
import sweetie.evaware.api.utils.neuro.AIPredictor;
import sweetie.evaware.api.utils.rotation.misc.AuraUtil;
import sweetie.evaware.api.utils.math.MathUtil;
import sweetie.evaware.api.utils.rotation.RotationUtil;
import sweetie.evaware.api.utils.rotation.manager.Rotation;
import sweetie.evaware.api.utils.rotation.manager.RotationManager;
import sweetie.evaware.api.utils.rotation.manager.RotationMode;
import sweetie.evaware.api.utils.rotation.manager.RotationStrategy;
import sweetie.evaware.api.utils.rotation.rotations.*;
import sweetie.evaware.api.utils.rotation.rotations.SlothRotation;
import sweetie.evaware.api.utils.math.MouseUtil;
import sweetie.evaware.api.utils.task.TaskPriority;
import sweetie.evaware.client.features.modules.combat.elytratarget.ElytraTargetModule;
import sweetie.evaware.client.features.modules.movement.MoveFixModule;

@ModuleRegister(name = "Aura", category = Category.COMBAT)
public class AuraModule extends Module {
    @Getter private static final AuraModule instance = new AuraModule();

    private final AIPredictor predictor = new AIPredictor();
    private final TargetManager targetManager = new TargetManager();
    public final CombatExecutor combatExecutor = new CombatExecutor();

    // aiming
    @Getter private final ModeSetting aimMode = new ModeSetting("Aim mode").value("Smooth").values(
            "Smooth", "Snap", "HvH",
            "Matrix", "Vulcan",
            "Spooky Time", "Fun Time", "Holy World", "Lony Grief", "Neuro", "MineBlaze", "Sloth"
    ).onAction(() -> {
        if (getAimMode().is("Neuro")) {
            if (predictor.isLoaded()) {
                predictor.close();
            }
            loadModel();
        } else {
            predictor.close();
        }
    });

    // targeting and distance
    private final SliderSetting distance = new SliderSetting("Distance").value(3f).range(2.5f, 6f).step(0.1f);
    private final SliderSetting preDistance = new SliderSetting("Pre distance").value(0.3f).range(0f, 3f).step(0.1f);
    private final MultiBooleanSetting targets = new MultiBooleanSetting("Targets").value(
            new BooleanSetting("Players").value(true),
            new BooleanSetting("Mobs").value(true),
            new BooleanSetting("Animals").value(true)
    );

    // options
    public final MultiBooleanSetting options = combatExecutor.options();

    private final BooleanSetting clientLook = new BooleanSetting("Client look").value(false);
    private final BooleanSetting elytraOverride = new BooleanSetting("Elytra override").value(false);
    private final SliderSetting elytraDistance = new SliderSetting("Elytra distance").value(4f).range(2.5f, 6f).step(0.1f).setVisible(elytraOverride::getValue);
    private final SliderSetting elytraPreDistance = new SliderSetting("Elytra pre distance").value(16f).range(0f, 32f).step(0.1f).setVisible(elytraOverride::getValue);

    public LivingEntity target;

    public AuraModule() {
        addSettings(aimMode, distance, preDistance, targets, options, clientLook,
                elytraOverride, elytraDistance, elytraPreDistance
        );
    }

    public float getPreDistance() {
        return (mc.player.isGliding() && elytraOverride.getValue()) ? elytraPreDistance.getValue() : preDistance.getValue();
    }

    public float getAttackDistance() {
        return (mc.player.isGliding() && elytraOverride.getValue()) ? elytraDistance.getValue() : distance.getValue();
    }

    @Override
    public void onDisable() {
        targetManager.releaseTarget();
        target = null;
        predictor.close();
    }

    @Override
    public void onEnable() {
        targetManager.releaseTarget();
        target = null;

        if (aimMode.is("Neuro") && !predictor.isLoaded()) {
            loadModel();
        }
    }

    public void loadModel() {
        predictor.loadModel("Default");
    }

    @Override
    public void onEvent() {
        predictor.onEvent();

        EventListener eventUpdate = UpdateEvent.getInstance().subscribe(new Listener<>(event -> {
            updateEventHandler();
        }));

        EventListener rotationUpdateEvent = RotationUpdateEvent.getInstance().subscribe(new Listener<>(event -> {
            postRotMoveEventHandler();
        }));

        EventListener attackEvent = AttackEvent.getInstance().subscribe(new Listener<>(event -> {
            AuraUtil.onAttack(aimMode.getValue());
        }));

        addEvents(predictor.getEventListeners());
        addEvents(eventUpdate, rotationUpdateEvent, attackEvent);
    }

    private void postRotMoveEventHandler() {
        if (target == null) return;

        Vec3d attackVector = getTargetVector(target);
        Rotation rotation = RotationUtil.fromVec3d(attackVector.subtract(mc.player.getEyePos()));

        rotateToTarget(target, attackVector, rotation);
    }

    private void updateEventHandler() {
        target = updateTarget();

        if (target == null) return;

        if (RotationUtil.getSpot(target).distanceTo(mc.player.getEyePos()) > getAttackDistance() + getPreDistance()) {
            targetManager.releaseTarget();
            return;
        }

        if (target != null) {
            attackTarget(target);
        }
    }

    private LivingEntity updateTarget() {
        TargetManager.EntityFilter filter = new TargetManager.EntityFilter(targets.getList());
        targetManager.searchTargets(mc.world.getEntities(), getAttackDistance() + getPreDistance());
        targetManager.validateTarget(filter::isValid);
        return targetManager.getCurrentTarget();
    }

    private void attackTarget(LivingEntity target) {
        combatExecutor.combatManager().configurable(
                new CombatExecutor.CombatConfigurable(
                        target,
                        RotationManager.getInstance().getRotation(),
                        distance.getValue(),
                        options.getList()
                )
        );

        if (mc.player.getEyePos().distanceTo(
                RotationUtil.rayCastBox(target, getTargetVector(target))
        ) > getAttackDistance()) return;

        combatExecutor.performAttack();
    }

    private void rotateToTarget(LivingEntity target, Vec3d targetVec, Rotation rotation) {
        RotationStrategy configurable = new RotationStrategy(getRotationMode(),
                MoveFixModule.enabled(), MoveFixModule.isFree()).clientLook(clientLook.getValue());

        boolean noHitRule = (!combatExecutor.combatManager().canAttack());

        if (usingElytraTarget() && ElytraTargetModule.getInstance().elytraRotationProcessor.customRotations.getValue()) return;

        if (noHitRule && aimMode.is("Snap")) {
            if (!(MoveFixModule.getInstance().isEnabled() && MoveFixModule.getInstance().targeting.getValue()))
                return;
            else rotation = new Rotation(mc.player.getYaw(), mc.player.getPitch());
        }

        RotationManager.getInstance().addRotation(new Rotation.VecRotation(rotation, targetVec), target, configurable, TaskPriority.HIGH, this);
    }

    private RotationMode getRotationMode() {
        return switch (aimMode.getValue()) {
            case "HvH"  -> new InstantRotation();
            case "Spooky Time" -> new SpookyTimeRotation(combatExecutor.combatManager().clickScheduler());
            case "Holy World" -> new UniversalRotation(MathUtil.randomInRange(125, 155), MathUtil.randomInRange(30, 60), true, true);
            case "Vulcan" -> new UniversalRotation(120, 60, false, false);
            case "Lony Grief" -> new LonyGriefRotation();
            case "Fun Time" -> new FunTimeRotation();
            case "Matrix" -> new MatrixRotation();
            case "Neuro" -> new NeuroRotation(predictor, 70, 10);
            case "Sloth" -> new SlothRotation();
            case "MineBlaze" -> new RotationMode("MineBlaze") {
                @Override
                public Rotation process(Rotation currentRotation, Rotation targetRotation, Vec3d vec3d, Entity entity) {
                    return getMineBlazeRotation((LivingEntity) entity);
                }
            };
            default -> new SmoothRotation();
        };
    }

    private Vec3d getTargetVector(LivingEntity target) {
        if (target == null) {
            return Vec3d.ZERO;
        }

        if (usingElytraTarget()) {
            return ElytraTargetModule.getInstance().elytraRotationProcessor.getPredictedPos(target);
        }

        return AuraUtil.getAimpoint(target, aimMode.getValue());
    }

    private boolean usingElytraTarget() {
        return target != null && ElytraTargetModule.getInstance().elytraRotationProcessor.using();
    }

    // MineBlaze rotation fields
    private float rotateVectorX = 0;
    private float rotateVectorY = 0;
    private float lastYaw = 0;
    private float lastPitch = 0;
    private boolean isInHitbox = false;
    private boolean isAccelerating = false;
    private long accelerationStartTime = 0;
    private int accelerationDelay = 0;
    private float currentSpeedMultiplier = 1.0f;
    private final java.util.Random random = new java.util.Random();

    private float calculateDynamicSpeed(float angleDelta, float maxSpeed) {
        if (angleDelta > 45f) {
            return maxSpeed * 0.6f;
        } else if (angleDelta > 20f) {
            return maxSpeed * 0.8f;
        } else if (angleDelta > 5f) {
            return maxSpeed * 1.2f;
        } else {
            return maxSpeed * 0.9f;
        }
    }

    private float calculateAccelerationFactor(float angleDelta) {
        float progress = Math.min(angleDelta / 90f, 1.0f);

        if (progress > 0.7f) {
            return 0.3f + (progress - 0.7f) / 0.3f * 0.7f;
        } else if (progress > 0.3f) {
            return 1.0f;
        } else {
            return 0.3f + progress / 0.3f * 0.7f;
        }
    }

    private float wrapDegrees(float degrees) {
        return MathHelper.wrapDegrees(degrees);
    }

    private float clamp(float value, float min, float max) {
        return MathHelper.clamp(value, min, max);
    }

    private boolean isCursorOnHitbox(float yaw, float pitch) {
        // Simple hitbox check - you can customize this based on your needs
        return Math.abs(yaw - mc.player.getYaw()) < 5f && Math.abs(pitch - mc.player.getPitch()) < 5f;
    }

    private Rotation getMineBlazeRotation(LivingEntity target) {
        if (target == null) return new Rotation(mc.player.getYaw(), mc.player.getPitch());

        Vec3d vec = target.getPos().add(0, target.getEyeHeight(target.getPose()) * 0.9, 0)
                .subtract(mc.player.getEyePos());

        float yawToTarget = (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(vec.z, vec.x)) - 90);
        float pitchToTarget = (float) (-Math.toDegrees(Math.atan2(vec.y, Math.sqrt(vec.x * vec.x + vec.z * vec.z))));

        boolean wasInHitbox = isInHitbox;
        isInHitbox = isCursorOnHitbox(yawToTarget, pitchToTarget);

        if (isInHitbox != wasInHitbox) {
            if (isInHitbox) {
                currentSpeedMultiplier = 0.2f;
                isAccelerating = false;
            } else {
                isAccelerating = true;
                accelerationStartTime = System.currentTimeMillis();
                accelerationDelay = 100 + random.nextInt(21);
            }
        }

        if (isAccelerating && System.currentTimeMillis() - accelerationStartTime >= accelerationDelay) {
            float accelerationProgress = Math.min((System.currentTimeMillis() - accelerationStartTime - accelerationDelay) / 200f, 1f);
            currentSpeedMultiplier = 0.2f + accelerationProgress * 1.0f;
            if (accelerationProgress >= 1f) {
                isAccelerating = false;
                currentSpeedMultiplier = 1.0f;
            }
        }

        float yaw;
        float pitch;

        float baseYawSpeed = 80.0f * 1.5f * currentSpeedMultiplier;
        float basePitchSpeed = 35.0f * 1.5f * currentSpeedMultiplier;

        float yawDelta = wrapDegrees(yawToTarget - rotateVectorX);
        float pitchDelta = wrapDegrees(pitchToTarget - rotateVectorY);

        if (this.target != null && this.options.getList().size() > 6 && this.options.getList().get(6).equals("No attack if eat")) {
            float attackSpeedMultiplier = 1.0f * currentSpeedMultiplier;
            yaw = rotateVectorX + yawDelta * attackSpeedMultiplier;
            pitch = clamp(rotateVectorY + pitchDelta * attackSpeedMultiplier, -89.0F, 89.0F);
        } else {
            float dynamicYawSpeed = calculateDynamicSpeed(Math.abs(yawDelta), baseYawSpeed);
            float dynamicPitchSpeed = calculateDynamicSpeed(Math.abs(pitchDelta), basePitchSpeed);

            float yawSpeed = Math.min(Math.max(Math.abs(yawDelta), 1.0f), dynamicYawSpeed);
            float pitchSpeed = Math.min(Math.max(Math.abs(pitchDelta), 1.0f), dynamicPitchSpeed);

            float accelerationFactor = calculateAccelerationFactor(Math.abs(yawDelta));
            yawSpeed *= accelerationFactor;
            pitchSpeed *= accelerationFactor;

            yaw = rotateVectorX + (yawDelta > 0 ? yawSpeed : -yawSpeed);
            pitch = clamp(rotateVectorY + (pitchDelta > 0 ? pitchSpeed : -pitchSpeed), -89.0F, 89.0F);
        }

        float time = mc.player.age * 0.8f;

        float circleAmplitude = 1.8f + (float) Math.sin(time * 0.4f) * 2.2f;
        yaw += (float) Math.sin(time * 1.3f) * circleAmplitude * 0.9f;
        pitch += (float) Math.cos(time * 1.1f) * circleAmplitude * 0.7f;

        float chaosFactor = isInHitbox ? 0.1f : 0.3f;
        if (mc.player.age % 2 == 0) {
            yaw += (random.nextFloat() - 0.5f) * chaosFactor;
            pitch += (random.nextFloat() - 0.5f) * chaosFactor * 0.6f;
        }

        float smoothSway = (float) Math.sin(time * 2.1f) * 0.008f;
        float smoothBob = (float) Math.cos(time * 1.8f) * 0.015f;
        yaw += smoothSway;
        pitch += smoothBob;

        float gcd = (float) MouseUtil.getGCD();
        float gcdRandomizer = 1.85f + random.nextFloat() * 0.45f;
        yaw -= (yaw - rotateVectorX) % (gcd * gcdRandomizer);
        pitch -= (pitch - rotateVectorY) % (gcd * gcdRandomizer);

        float maxYawChange = 32.0f + (float) Math.sin(time * 0.7f) * 6.0f;
        float maxPitchChange = 25.0f + (float) Math.cos(time * 0.8f) * 5.0f;

        yaw = rotateVectorX + clamp(yaw - rotateVectorX, -maxYawChange, maxYawChange);
        pitch = clamp(rotateVectorY + clamp(pitch - rotateVectorY, -maxPitchChange, maxPitchChange), -89.0F, 89.0F);

        rotateVectorX = yaw;
        rotateVectorY = pitch;
        lastYaw = yaw;
        lastPitch = pitch;

        if (this.options.getList().size() > 4 && this.options.getList().get(4).equals("Always shield")) {
            mc.player.setYaw(yaw);
            mc.player.setPitch(pitch);
        }

        return new Rotation(yaw, pitch);
    }
}
