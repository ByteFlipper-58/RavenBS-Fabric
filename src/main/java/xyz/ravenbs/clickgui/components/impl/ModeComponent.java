package xyz.ravenbs.clickgui.components.impl;

import java.awt.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.resource.language.I18n;
import xyz.ravenbs.clickgui.ClickGuiScreen;
import xyz.ravenbs.clickgui.components.Component;
import xyz.ravenbs.module.setting.impl.ModeSetting;

public class ModeComponent extends Component {
    private final ModeSetting setting;
    private final ModuleComponent parent;
    private int offset;
    private boolean isHovered;

    public ModeComponent(ModeSetting setting, ModuleComponent parent, int offset) {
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

        context.fill(x, y, x + width, y + height, new Color(0, 0, 0, 160).getRGB());

        net.minecraft.client.font.TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        String name = setting.getLocalizedName();
        String optionName = setting.getLocalizedOption();
        String mod = ": " + optionName;
        String text = name + mod;

        if (tr.getWidth(text) > width - 10) {
            int modWidth = tr.getWidth(mod);
            int availableForName = width - 10 - modWidth;
            String suffix = "...";
            int suffixWidth = tr.getWidth(suffix);

            if (availableForName > suffixWidth) {
                while (tr.getWidth(name) + suffixWidth > availableForName && name.length() > 0) {
                    name = name.substring(0, name.length() - 1);
                }
                name = name + suffix;
                text = name + mod;
            } else {
                String combined = name + mod;
                while (tr.getWidth(combined) + suffixWidth > width - 10 && combined.length() > 0) {
                    combined = combined.substring(0, combined.length() - 1);
                }
                text = combined + suffix;
            }
        }

        context.drawText(tr, text, x + 7, y + 4, isHovered ? -1 : Color.GRAY.getRGB(), true);

        if (isHovered && MinecraftClient.getInstance().currentScreen instanceof ClickGuiScreen gui) {
            String desc = setting.getOptionTooltip();
            if (desc != null && !desc.isEmpty()) {
                String title = setting.getLocalizedName() + ": " + optionName
                        + " (" + (setting.getInput() + 1) + "/" + setting.getOptions().length + ")";
                String hint = I18n.hasTranslation("raven.gui.mode_hint")
                        ? I18n.translate("raven.gui.mode_hint")
                        : "LMB/RMB to switch";
                gui.setTooltip(title, desc, hint);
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

        boolean hovered = isHovering(mouseX, mouseY, x, y, width, height);
        if (hovered && button == 0) {
            setting.cycle();
            return true;
        }
        if (hovered && button == 1) {
            setting.cycleBack();
            return true;
        }
        return false;
    }

    @Override
    public int getHeight() {
        return setting.isVisible() ? 16 : 0;
    }

    private boolean isHovering(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    @Override
    public void setOffset(int offset) {
        this.offset = offset;
    }
}
