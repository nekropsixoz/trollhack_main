package sweetie.evaware.client.ui.widget.overlay;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Language;
import sweetie.evaware.api.utils.color.UIColors;
import sweetie.evaware.api.utils.other.TextUtil;
import sweetie.evaware.api.utils.render.RenderUtil;
import sweetie.evaware.client.ui.widget.ContainerWidget;
import java.awt.Color;
import java.util.*;

public class PotionsWidget extends ContainerWidget {
    private static final Set<String> BAD = Set.of("wither", "poison", "slowness", "weakness", "mining_fatigue", "nausea", "blindness", "hunger", "levitation", "unluck");
    private static final Set<String> GOOD = Set.of("speed", "strength", "regeneration", "fire_resistance", "absorption");

    public PotionsWidget() {
        super(3f, 120f);
    }

    @Override
    public String getName() {
        return "Potions";
    }

    @Override
    protected Map<String, ContainerElement.ColoredString> getCurrentData() {
        return null;
    }

    @Override
    public void render(MatrixStack ms) {
        List<StatusEffectInstance> effects = mc.player.getActiveStatusEffects().values().stream().sorted(Comparator.comparing(e -> Language.getInstance().get(e.getTranslationKey()))).toList();
        if (effects.isEmpty()) {
            getDraggable().setWidth(0);
            getDraggable().setHeight(0);
            return;
        }

        float x = getDraggable().getX();
        float y = getDraggable().getY();
        float p = scaled(3f);
        float fS = scaled(6f);
        float gap = scaled(2f);

        String title = "potions";
        float titleW = getSemiBoldFont().getWidth(title, fS);
        float maxW = titleW + p * 2;

        for (StatusEffectInstance e : effects) {
            String name = Language.getInstance().get(e.getTranslationKey());
            String amp = e.getAmplifier() > 0 ? " > " + TextUtil.toRoman(e.getAmplifier() + 1) : "";
            String dur = TextUtil.getDurationText(e.getDuration());
            float w = getMediumFont().getWidth(name + amp, fS) + getMediumFont().getWidth(dur, fS) + p * 2 + gap;
            if (w > maxW) maxW = w;
        }

        float headerH = fS + p * 2;
        float h = (fS + gap) * effects.size() + p * 2;

        RenderUtil.RECT.draw(ms, x, y, maxW, headerH + h, 2f, new Color(0, 0, 0, 120));
        RenderUtil.RECT.draw(ms, x, y, maxW, headerH, 2f, new Color(0, 0, 0, 120));
        RenderUtil.RECT.draw(ms, x, y, maxW, scaled(1f), 0, UIColors.primary());

        getSemiBoldFont().drawText(ms, title, x + p, y + p, fS, Color.WHITE);

        float cY = y + headerH + p;
        for (StatusEffectInstance e : effects) {
            String name = Language.getInstance().get(e.getTranslationKey());
            String amp = e.getAmplifier() > 0 ? " > " + TextUtil.toRoman(e.getAmplifier() + 1) : "";
            String dur = TextUtil.getDurationText(e.getDuration());

            String id = e.getEffectType().getKey().get().getValue().getPath();
            Color nameC = BAD.contains(id) ? UIColors.negativeColor() : GOOD.contains(id) ? UIColors.positiveColor() : UIColors.textColor();

            getMediumFont().drawText(ms, name + amp, x + p, cY, fS, nameC);
            float dW = getMediumFont().getWidth(dur, fS);
            getMediumFont().drawText(ms, dur, x + maxW - p - dW, cY, fS, Color.WHITE);
            cY += fS + gap;
        }

        getDraggable().setWidth(maxW);
        getDraggable().setHeight(headerH + h);
    }
}