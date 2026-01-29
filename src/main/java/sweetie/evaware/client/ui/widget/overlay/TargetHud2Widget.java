package sweetie.evaware.client.ui.widget.overlay;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import sweetie.evaware.api.event.events.render.Render2DEvent;
import sweetie.evaware.api.system.interfaces.QuickImports;
import sweetie.evaware.api.utils.animation.AnimationUtil;
import sweetie.evaware.api.utils.math.MathUtil;
import sweetie.evaware.api.utils.render.RenderUtil;
import sweetie.evaware.client.features.modules.combat.AuraModule;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import sweetie.evaware.client.ui.widget.Widget;

import java.util.List;
import java.util.stream.StreamSupport;
import java.awt.*;

public class TargetHud2Widget extends Widget implements QuickImports {
    private final AnimationUtil showAnimation = new AnimationUtil();
    private LivingEntity target;
    private float healthAnimation = 0f;
    private float prevHealth = 0f;
    private float damageAnimation = 0f;

    public TargetHud2Widget() {
        super(10f, 40f);
    }

    @Override
    public String getName() {
        return "Target Hud 2";
    }

    @Override
    public void render(Render2DEvent.Render2DEventData event) {
        MatrixStack ms = event.matrixStack();
        DrawContext context = event.context();

        update();
        LivingEntity pretendTarget = getTarget();

        if (pretendTarget != null) {
            target = pretendTarget;
        }

        if (showAnimation.getValue() <= 0.0 || target == null) return;

        float anim = (float) showAnimation.getValue();
        healthAnimation = MathHelper.clamp(MathUtil.interpolate(healthAnimation, target.getHealth() / target.getMaxHealth(), 0.3f), 0f, 1f);

        ms.push();
        float x = getDraggable().getX();
        float y = getDraggable().getY();
        ms.translate(x, y, 0);
        ms.scale(anim, anim, 1f);
        ms.translate(-x, -y, 0);
        drawTargetHud(ms, context, anim);
        ms.pop();
    }

    private void drawTargetHud(MatrixStack ms, DrawContext context, float anim) {
        float x = getDraggable().getX();
        float y = getDraggable().getY();
        float p = scaled(3f);
        float gap = scaled(2f);
        float fS = scaled(6f);
        float modelWidth = scaled(30f);
        float hpBarH = scaled(4f);

        float hp = target.getHealth();
        float absorption = target.getAbsorptionAmount();
        float maxHp = target.getMaxHealth();
        String nameText = target.getName().getString();
        String hpText = "HP: " + String.format("%.1f", hp + absorption);
        String distText = "Dist: " + String.format("%.1f", mc.player.distanceTo(target));

        float nameW = getSemiBoldFont().getWidth(nameText, fS);
        float hpBarW = Math.max(nameW, scaled(70f));

        List<ItemStack> armor = StreamSupport.stream(target.getArmorItems().spliterator(), false)
            .filter(stack -> !stack.isEmpty())
            .toList();

        float armorSize = scaled(8f);
        float armorGap = scaled(1f);
        float armorW = (armorSize + armorGap) * armor.size() - armorGap;

        float contentW = Math.max(hpBarW, armorW) + p * 2;
        float totalW = modelWidth + gap + contentW;
        float totalH = p * 3 + fS * 2 + hpBarH + gap + armorSize;

        int fullAlpha = (int) (anim * 255f);

        if (hp < prevHealth) {
            damageAnimation = 1f;
        }
        prevHealth = hp;
        damageAnimation = MathHelper.clamp(damageAnimation - 0.02f, 0f, 1f);

        healthAnimation = MathHelper.clamp(MathUtil.interpolate(healthAnimation, hp / maxHp, 0.3f), 0f, 1f);

        // Background with rounded corners and layered effect
        float borderRadius = 4f;
        RenderUtil.BLUR_RECT.draw(ms, x - 2.5f, y - 2.5f, totalW + 5f, totalH + 5f, borderRadius, new Color(50, 50, 50, (int)(180 * anim)));
        RenderUtil.BLUR_RECT.draw(ms, x - 1.5f, y - 1.5f, totalW + 3f, totalH + 3f, borderRadius, new Color(50, 50, 50, (int)(255 * anim)));
        RenderUtil.BLUR_RECT.draw(ms, x - 0.5f, y - 0.5f, totalW + 1f, totalH + 1f, borderRadius, new Color(70, 70, 70, (int)(255 * anim)));
        RenderUtil.BLUR_RECT.draw(ms, x, y, totalW, totalH, borderRadius, new Color(12, 12, 12, (int)(255 * anim)));

        // Gradient top border
        RenderUtil.GRADIENT_RECT.draw(ms, x, y, totalW, 1.2f, borderRadius, sweetie.evaware.api.utils.color.UIColors.primary(fullAlpha), sweetie.evaware.api.utils.color.UIColors.primary(fullAlpha), sweetie.evaware.api.utils.color.UIColors.secondary(fullAlpha), sweetie.evaware.api.utils.color.UIColors.secondary(fullAlpha));

        // Player Model
        if (target instanceof LivingEntity) {
            float modelX = x + modelWidth / 2f;
            float modelY = y + totalH / 2f + scaled(5f);
            int size = (int)(totalH * 0.4f);
            
            Quaternionf quaternionf = new Quaternionf().rotateZ((float)Math.PI);
            Quaternionf quaternionf2 = new Quaternionf().rotateX((float)Math.toRadians(-10));
            quaternionf.mul(quaternionf2);

            InventoryScreen.drawEntity(context, (int)modelX, (int)modelY, size, new Vector3f(), quaternionf, quaternionf2, target);
        }

        float contentX = x + modelWidth + gap;
        float contentY = y + p;

        getSemiBoldFont().drawText(ms, nameText, contentX, contentY, fS, new Color(255, 255, 255, fullAlpha));

        float hpBarY = contentY + fS + gap;
        RenderUtil.RECT.draw(ms, contentX, hpBarY, hpBarW, hpBarH, 2f, new Color(0, 0, 0, (int) (180 * anim)));

        float healthWidth = hpBarW * healthAnimation;
        RenderUtil.RECT.draw(ms, contentX, hpBarY, healthWidth, hpBarH, 2f, new Color(0, 255, 0, fullAlpha));

        if (absorption > 0) {
            float absRatio = Math.min(absorption / maxHp, 1f);
            float absWidth = hpBarW * absRatio;
            RenderUtil.RECT.draw(ms, contentX, hpBarY, absWidth, hpBarH, 2f, new Color(255, 200, 0, (int) (180 * anim)));
        }

        float infoY = hpBarY + hpBarH + gap;
        getMediumFont().drawText(ms, hpText, contentX, infoY, fS, new Color(255, 255, 255, fullAlpha));
        float distW = getMediumFont().getWidth(distText, fS);
        getMediumFont().drawText(ms, distText, contentX + hpBarW - distW, infoY, fS, new Color(255, 255, 255, fullAlpha));

        if (!armor.isEmpty()) {
            float armorY = infoY + fS + gap;
            float armorX = contentX;
            float itemScale = armorSize / 16f;
            for (ItemStack stack : armor) {
                ms.push();
                ms.translate(armorX, armorY, 0);
                ms.scale(itemScale, itemScale, 1f);
                context.drawItem(stack, 0, 0);
                ms.pop();
                armorX += armorSize + armorGap;
            }
        }

        getDraggable().setWidth(totalW);
        getDraggable().setHeight(totalH);
    }

    @Override
    public void render(MatrixStack matrixStack) {}

    private void update() {
        showAnimation.update();
        showAnimation.run(getTarget() != null ? 1.0 : 0.0, getDuration(), getEasing());
    }

    private LivingEntity getTarget() {
        AuraModule aura = AuraModule.getInstance();

        if (aura.isEnabled() && aura.target != null) {
            return aura.target;
        }

        if (mc.currentScreen instanceof ChatScreen) {
            return mc.player;
        }

        return null;
    }
}