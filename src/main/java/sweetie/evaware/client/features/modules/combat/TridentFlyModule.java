package sweetie.evaware.client.features.modules.combat;

import lombok.Getter;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import sweetie.evaware.api.event.EventListener;
import sweetie.evaware.api.event.Listener;
import sweetie.evaware.api.event.events.client.TickEvent;
import sweetie.evaware.api.module.Category;
import sweetie.evaware.api.module.Module;
import sweetie.evaware.api.module.ModuleRegister;
import sweetie.evaware.api.module.setting.BooleanSetting;
import sweetie.evaware.api.module.setting.SliderSetting;
import sweetie.evaware.api.system.backend.SharedClass;

/**
 * Allows you to fly using tridents
 * 
 * @author EvaWare Team
 * @since 1.0
 */
@ModuleRegister(name = "Trident Fly", category = Category.COMBAT)
public class TridentFlyModule extends Module {
    @Getter private static final TridentFlyModule instance = new TridentFlyModule();

    private final BooleanSetting allowNoWater = new BooleanSetting("Allow No Water").value(true);
    private final BooleanSetting instant = new BooleanSetting("Instant").value(true);
    private final BooleanSetting spam = new BooleanSetting("Spam").value(false);
    private final SliderSetting ticks = new SliderSetting("Ticks").value(3f).range(0f, 20f).step(1f).setVisible(spam::getValue);

    private boolean wasUsingTrident = false;

    public TridentFlyModule() {
        addSettings(allowNoWater, instant, spam, ticks);
    }

    @Override
    public void onEvent() {
        EventListener tickEvent = TickEvent.getInstance().subscribe(new Listener<>(event -> {
            handleTridentSpam();
        }));

        addEvents(tickEvent);
    }

    private void handleTridentSpam() {
        if (!spam.getValue() || mc.player == null) return;

        boolean isUsingTrident = mc.player.isUsingItem() && mc.player.getMainHandStack().getItem() == Items.TRIDENT;
        
        if (isUsingTrident && !wasUsingTrident) {
            // Started using trident
            wasUsingTrident = true;
        } else if (wasUsingTrident && !isUsingTrident) {
            // Stopped using trident
            wasUsingTrident = false;
        } else if (isUsingTrident && mc.player.getItemUseTime() >= ticks.getValue()) {
            // Release trident after specified ticks
            sendPacket(new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, Direction.DOWN));
            mc.player.stopUsingItem();
            wasUsingTrident = false;
        }
    }

    /**
     * Checks if trident should work without water
     * This would be called from a mixin that checks water conditions
     */
    public boolean shouldAllowNoWater() {
        return isEnabled() && allowNoWater.getValue();
    }

    /**
     * Checks if trident pullback should be instant
     * This would be called from a mixin that handles trident charging
     */
    public boolean shouldInstantPullback() {
        return isEnabled() && instant.getValue();
    }

    /**
     * Utility method to send packets through the network manager
     */
    private void sendPacket(PlayerActionC2SPacket packet) {
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(packet);
        }
    }
}