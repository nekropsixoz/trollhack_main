package sweetie.evaware.client.ui.widget.overlay;

import net.minecraft.client.util.math.MatrixStack;
import sweetie.evaware.api.module.Module;
import sweetie.evaware.api.module.ModuleManager;
import sweetie.evaware.api.system.backend.KeyStorage;
import sweetie.evaware.api.utils.color.UIColors;
import sweetie.evaware.api.utils.render.RenderUtil;
import sweetie.evaware.client.ui.widget.ContainerWidget;
import java.awt.Color;
import java.util.*;

public class KeybindsWidget extends ContainerWidget {

    public KeybindsWidget() {
        super(3f, 120f);
    }

    @Override
    public String getName() {
        return "Keybinds";
    }

    @Override
    protected Map<String, ContainerElement.ColoredString> getCurrentData() {
        return null;
    }

    @Override
    public void render(MatrixStack ms) {
        List<Module> keybinds = ModuleManager.getInstance().getModules().stream()
            .filter(m -> m.isEnabled() && m.hasBind())
            .sorted(Comparator.comparing(Module::getName))
            .toList();

        if (keybinds.isEmpty()) {
            getDraggable().setWidth(0);
            getDraggable().setHeight(0);
            return;
        }

        float x = getDraggable().getX();
        float y = getDraggable().getY();
        float p = scaled(3f);
        float fS = scaled(6f);
        float gap = scaled(2f);

        String title = "keybinds";
        float titleW = getSemiBoldFont().getWidth(title, fS);
        float maxW = titleW + p * 2;

        for (Module m : keybinds) {
            String name = m.getName();
            String key = "[" + KeyStorage.getBind(m.getBind()) + "]";
            float w = getMediumFont().getWidth(name, fS) + getMediumFont().getWidth(key, fS) + p * 2 + gap;
            if (w > maxW) maxW = w;
        }

        float headerH = fS + p * 2;
        float h = (fS + gap) * keybinds.size() + p * 2;

        RenderUtil.RECT.draw(ms, x, y, maxW, headerH + h, 2f, new Color(0, 0, 0, 120));
        RenderUtil.RECT.draw(ms, x, y, maxW, headerH, 2f, new Color(0, 0, 0, 120));
        RenderUtil.RECT.draw(ms, x, y, maxW, scaled(1f), 0, UIColors.primary());

        getSemiBoldFont().drawText(ms, title, x + p, y + p, fS, Color.WHITE);

        float cY = y + headerH + p;
        for (Module m : keybinds) {
            String name = m.getName();
            String key = "[" + KeyStorage.getBind(m.getBind()) + "]";

            getMediumFont().drawText(ms, name, x + p, cY, fS, Color.WHITE);
            float kW = getMediumFont().getWidth(key, fS);
            getMediumFont().drawText(ms, key, x + maxW - p - kW, cY, fS, Color.LIGHT_GRAY);
            cY += fS + gap;
        }

        getDraggable().setWidth(maxW);
        getDraggable().setHeight(headerH + h);
    }
}