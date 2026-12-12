package xyz.ravenbs.clickgui.components.impl;

import java.awt.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import xyz.ravenbs.clickgui.ClickGuiScreen;
import xyz.ravenbs.clickgui.components.Component;
import xyz.ravenbs.module.setting.impl.ButtonSetting;
import xyz.ravenbs.module.setting.impl.DisclosureSetting;

public class ButtonComponent extends Component {
    private final ButtonSetting setting;
    private final ModuleComponent parent;
    private int offset;
    private boolean isHovered;

    public ButtonComponent(ButtonSetting setting, ModuleComponent parent, int offset) {
        this.setting = setting;
        this.parent = parent;
        this.offset = offset;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!setting.isVisible()) return;
        CategoryComponent category = parent.getParent();
        int x = category.getCurrentX();
        int y = category.getCurrentY() + category.height + parent.getOffset() + this.offset - category.getCurrentScrollY();
        int width = category.getCurrentWidth();
        int height = 16;

        if (!category.isRowVisible(y, height)) {
            return;
        }

        isHovered = category.isMouseWithinClip(mouseY) && isHovering(mouseX, mouseY, x, y, width, height);

        context.fill(x, y, x + width, y + height, new Color(0, 0, 0, 140).getRGB());

        net.minecraft.client.font.TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        String name = setting.getLocalizedName();
        int textWidth = tr.getWidth(name);

        if (textWidth > width - 20) {
            String suffix = "...";
            int suffixWidth = tr.getWidth(suffix);
            while (textWidth + suffixWidth > width - 20 && name.length() > 0) {
                name = name.substring(0, name.length() - 1);
                textWidth = tr.getWidth(name);
            }
            name = name + suffix;
        }

        context.drawText(tr, name, x + 7, y + 4, isHovered ? -1 : Color.GRAY.getRGB(), true);

        if (setting instanceof DisclosureSetting) {
            context.drawText(tr, setting.isToggled() ? "-" : "+", x + width - 12, y + 4, 0xFF55CCFF, true);
        } else if (setting.isToggled()) {
            context.drawText(tr, "V", x + width - 12, y + 4, new Color(24, 154, 255).getRGB(), true);
        }

        if (isHovered && MinecraftClient.getInstance().currentScreen instanceof ClickGuiScreen gui) {
            String tip = setting.getTooltip();
            if (tip != null && !tip.isEmpty()) {
                gui.setTooltip(setting.getLocalizedName(), tip, null);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!setting.isVisible()) return false;
        CategoryComponent category = parent.getParent();
        int x = category.getCurrentX();
        int y = category.getCurrentY() + category.height + parent.getOffset() + this.offset - category.getCurrentScrollY();
        int width = category.getCurrentWidth();
        int height = 16;

        if (!category.isRowVisible(y, height) || !category.isMouseWithinClip(mouseY)) {
            return false;
        }

        if (isHovering(mouseX, mouseY, x, y, width, height) && button == 0) {
            setting.toggle();
            return true;
        }
        return false;
    }

    @Override
    public int getHeight() {
        return setting.isVisible() ? 16 : 0;
    }

    @Override
    public void onGuiClosed() {
        if (setting instanceof DisclosureSetting) {
            setting.setEnabled(false);
        }
    }

    private boolean isHovering(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    @Override
    public void setOffset(int offset) {
        this.offset = offset;
    }
}
