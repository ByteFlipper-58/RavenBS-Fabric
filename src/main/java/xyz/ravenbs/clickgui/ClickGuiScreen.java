package xyz.ravenbs.clickgui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import xyz.ravenbs.clickgui.components.Component;
import xyz.ravenbs.clickgui.components.impl.CategoryComponent;
import xyz.ravenbs.clickgui.components.impl.ModuleComponent;
import xyz.ravenbs.clickgui.components.impl.ProfilesCategoryComponent;
import xyz.ravenbs.clickgui.components.impl.StringComponent;
import xyz.ravenbs.module.ModuleCategory;
import xyz.ravenbs.platform.render.GuiRenderBridge;

public class ClickGuiScreen extends Screen {
    private static final int SETTINGS_PANEL_WIDTH = 160;
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int TOOLTIP_MAX_WIDTH = 185;

    private static final class SettingsLayout {
        final int x;
        final int y;
        final int totalHeight;
        final int visibleHeight;
        final int contentStartY;
        final boolean needsScroll;
        final int maxScroll;
        final int itemWidth;

        SettingsLayout(
                int x,
                int y,
                int totalHeight,
                int visibleHeight,
                int contentStartY,
                boolean needsScroll,
                int maxScroll,
                int itemWidth
        ) {
            this.x = x;
            this.y = y;
            this.totalHeight = totalHeight;
            this.visibleHeight = visibleHeight;
            this.contentStartY = contentStartY;
            this.needsScroll = needsScroll;
            this.maxScroll = maxScroll;
            this.itemWidth = itemWidth;
        }
    }

    // Cascading State
    private static final List<CategoryComponent> categories = new ArrayList<>();

    // Sticky state (to allow moving mouse between panels without instant close)
    private CategoryComponent stickyCategory = null;
    private ModuleComponent stickyModule = null;

    // Scroll state for each panel
    private int modulesScrollY = 0;
    private int settingsScrollY = 0;

    // Tooltip State
    private String tooltipTitle = null;
    private String tooltipBody = null;
    private String tooltipHint = null;

    public ClickGuiScreen() {
        super(Text.of("ClickGui"));
    }

    @Override
    protected void init() {
        if (categories.isEmpty()) {
            for (ModuleCategory cat : ModuleCategory.values()) {
                if (cat == ModuleCategory.profiles) {
                    categories.add(new ProfilesCategoryComponent(0, 0));
                } else {
                    categories.add(new CategoryComponent(cat, 0, 0));
                }
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        clearTooltip();

        // Update Sticky State based on Hover Paths
        updateCascadingState(mouseX, mouseY);

        // Render Root Column (Categories)
        int catX = 10;
        int catY = 20;
        int catW = 100;
        int catH = 20;

        int currentY = catY;
        for (CategoryComponent cat : categories) {
            boolean isHovered = (mouseX >= catX && mouseX < catX + catW && mouseY >= currentY && mouseY < currentY + catH);
            boolean isActive = (cat == stickyCategory);

            int color = new Color(0, 0, 0, 160).getRGB();
            if (isActive) color = new Color(24, 154, 255, 180).getRGB();
            else if (isHovered) color = new Color(50, 50, 50, 160).getRGB();

            context.fill(catX, currentY, catX + catW, currentY + catH, color);

            int textX = catX + 5;
            if (cat.getIcon() != null) {
                context.drawItem(cat.getIcon(), catX + 4, currentY + 2);
                textX += 18;
            }

            String catName = cat.category.name();
            String key = "raven.category." + catName.toLowerCase();
            if (net.minecraft.client.resource.language.I18n.hasTranslation(key)) {
                catName = net.minecraft.client.resource.language.I18n.translate(key);
            } else {
                catName = catName.substring(0, 1).toUpperCase() + catName.substring(1).toLowerCase();
            }

            context.drawText(MinecraftClient.getInstance().textRenderer, catName, textX, currentY + 6, -1, true);

            if (isActive || isHovered) {
                context.drawText(MinecraftClient.getInstance().textRenderer, ">", catX + catW - 10, currentY + 6, -1, true);
            }

            cat.x = catX;
            cat.y = currentY;
            cat.width = catW;
            cat.height = catH;

            currentY += catH + 1;
        }

        // Render Level 2: Modules (if Category Active)
        if (stickyCategory != null) {
            renderModules(context, mouseX, mouseY, stickyCategory, delta);
        }

        super.render(context, mouseX, mouseY, delta);

        // Render floating tooltip on top of everything, outside scissor regions
        renderTooltip(context, mouseX, mouseY);
    }

    private void renderModules(DrawContext context, int mouseX, int mouseY, CategoryComponent cat, float delta) {
        int modW = (cat.category == ModuleCategory.profiles) ? 140 : 110;
        int modX = cat.x + cat.width;

        List<Component> modules = cat.getModules();
        int totalH = modules.size() * 16;

        int modY = getModulePanelY(cat, totalH);

        int availableH = this.height - modY - 10;
        if (availableH < 50) availableH = 50;

        boolean needsScroll = totalH > availableH;
        int visibleH = needsScroll ? availableH : totalH;

        int maxScroll = Math.max(0, totalH - visibleH);
        if (modulesScrollY > maxScroll) modulesScrollY = maxScroll;
        if (modulesScrollY < 0) modulesScrollY = 0;

        context.fill(modX, modY, modX + modW, modY + visibleH, new Color(0, 0, 0, 140).getRGB());

        if (needsScroll && maxScroll > 0) {
            int scrollbarH = Math.max(20, (int) ((float) visibleH / totalH * visibleH));
            int scrollbarY = modY + (int) ((float) modulesScrollY / maxScroll * (visibleH - scrollbarH));
            context.fill(modX + modW - 3, modY, modX + modW, modY + visibleH, 0x35FFFFFF);
            context.fill(modX + modW - 3, scrollbarY, modX + modW, scrollbarY + scrollbarH, new Color(255, 255, 255, 140).getRGB());
        }

        if (needsScroll) {
            GuiRenderBridge.enableScissor(context, modX, modY, modW, visibleH);
        }

        int currentY = modY - modulesScrollY;
        ModuleComponent activeModuleToRender = null;

        cat.setLayoutOverride(modX, modY, modW, modulesScrollY, modY, modY + visibleH);

        for (Component c : modules) {
            if (c instanceof ModuleComponent mod) {
                if (mod == stickyModule) {
                    activeModuleToRender = mod;
                }

                if (needsScroll && (currentY + 16 < modY || currentY > modY + visibleH)) {
                    currentY += 16;
                    continue;
                }

                boolean isHovered = (mouseX >= modX && mouseX < modX + modW && mouseY >= currentY && mouseY < currentY + 16);
                if (needsScroll) {
                    isHovered = isHovered && mouseY >= modY && mouseY < modY + visibleH;
                }
                boolean isActive = (mod == stickyModule);

                int bgColor = mod.isEnabled() ? new Color(24, 154, 255, 120).getRGB() : new Color(0, 0, 0, 0).getRGB();
                if (isActive) bgColor = new Color(24, 154, 255, 200).getRGB();
                else if (isHovered) bgColor = new Color(255, 255, 255, 40).getRGB();

                context.fill(modX, currentY, modX + modW - (needsScroll ? 4 : 0), currentY + 16, bgColor);
                context.drawText(MinecraftClient.getInstance().textRenderer, mod.getName(), modX + 5, currentY + 4, mod.isEnabled() ? -1 : Color.LIGHT_GRAY.getRGB(), true);

                if (mod.hasSettings()) {
                    context.drawText(MinecraftClient.getInstance().textRenderer, "+", modX + modW - (needsScroll ? 17 : 13), currentY + 4, Color.GRAY.getRGB(), true);
                } else if (mod.getDescription() != null && !mod.getDescription().isEmpty()) {
                    context.drawText(MinecraftClient.getInstance().textRenderer, "?", modX + modW - (needsScroll ? 17 : 13), currentY + 4, Color.GRAY.getRGB(), true);
                }

                currentY += 16;
            }
        }

        cat.clearLayoutOverride();

        if (needsScroll) {
            GuiRenderBridge.disableScissor(context);
        }

        // Render active module's settings panel outside the modules scissor region
        if (activeModuleToRender != null) {
            renderSettings(context, mouseX, mouseY, cat, activeModuleToRender, delta);
        }
    }

    private void renderSettings(DrawContext context, int mouseX, int mouseY, CategoryComponent cat, ModuleComponent mod, float delta) {
        SettingsLayout layout = getSettingsLayout(cat, mod);
        if (layout == null) {
            return;
        }

        if (settingsScrollY > layout.maxScroll) settingsScrollY = layout.maxScroll;
        if (settingsScrollY < 0) settingsScrollY = 0;

        // Panel background
        context.fill(layout.x, layout.y, layout.x + SETTINGS_PANEL_WIDTH, layout.y + layout.visibleHeight, new Color(0, 0, 0, 200).getRGB());

        // Scrollbar when settings exceed viewport height
        if (layout.needsScroll && layout.maxScroll > 0) {
            int trackX = layout.x + SETTINGS_PANEL_WIDTH - 3;
            context.fill(trackX, layout.y, trackX + 3, layout.y + layout.visibleHeight, 0x35FFFFFF);
            int thumbH = Math.max(20, (int) ((float) layout.visibleHeight / layout.totalHeight * layout.visibleHeight));
            int thumbY = layout.y + (int) ((float) settingsScrollY / layout.maxScroll * (layout.visibleHeight - thumbH));
            context.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, new Color(24, 154, 255, 210).getRGB());
        }

        if (layout.needsScroll) {
            GuiRenderBridge.enableScissor(context, layout.x, layout.y, layout.itemWidth, layout.visibleHeight);
        }

        // Render wrapped module description
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        List<String> descLines = wrapDescription(mod.getDescription(), layout.itemWidth - 10);
        int descY = layout.y - settingsScrollY;
        if (!descLines.isEmpty()) {
            for (String line : descLines) {
                if (descY + 12 > layout.y && descY < layout.y + layout.visibleHeight) {
                    context.drawText(tr, line, layout.x + 4, descY + 4, -1, true);
                }
                descY += 10;
            }
        }

        List<Component> settings = mod.getSettings();
        syncSettingOffsets(settings);

        cat.setLayoutOverride(
                layout.x,
                layout.contentStartY - cat.height - mod.getOffset() - 16,
                layout.itemWidth,
                settingsScrollY,
                layout.y,
                layout.y + layout.visibleHeight
        );

        for (Component s : settings) {
            s.render(context, mouseX, mouseY, delta);
        }

        cat.clearLayoutOverride();

        if (layout.needsScroll) {
            GuiRenderBridge.disableScissor(context);
        }
    }

    @Override
    public boolean /*? >=1.21.11 {*//*mouseClicked(net.minecraft.client.gui.Click click, boolean doubled)*//*?} else {*/mouseClicked(double mouseX, double mouseY, int button)/*?}*/ {
        //? if >=1.21.11 {
        /*double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        *///?}
        if (stickyModule != null && stickyCategory != null) {
            SettingsLayout settingsLayout = getSettingsLayout(stickyCategory, stickyModule);
            if (settingsLayout != null
                    && mouseX >= settingsLayout.x
                    && mouseX <= settingsLayout.x + settingsLayout.itemWidth
                    && mouseY >= settingsLayout.y
                    && mouseY <= settingsLayout.y + settingsLayout.visibleHeight) {
                if (settingsScrollY > settingsLayout.maxScroll) settingsScrollY = settingsLayout.maxScroll;
                if (settingsScrollY < 0) settingsScrollY = 0;

                List<Component> settings = stickyModule.getSettings();
                syncSettingOffsets(settings);

                CategoryComponent cat = stickyModule.getParent();
                cat.setLayoutOverride(
                        settingsLayout.x,
                        settingsLayout.contentStartY - cat.height - stickyModule.getOffset() - 16,
                        settingsLayout.itemWidth,
                        settingsScrollY,
                        settingsLayout.y,
                        settingsLayout.y + settingsLayout.visibleHeight
                );

                boolean handled = false;
                try {
                    for (Component s : settings) {
                        if (s.mouseClicked(mouseX, mouseY, button)) {
                            handled = true;
                            break;
                        }
                    }
                } finally {
                    cat.clearLayoutOverride();
                }

                if (handled) return true;
            }
        }

        if (stickyCategory != null) {
            int modX = stickyCategory.x + stickyCategory.width;
            int modW = (stickyCategory.category == ModuleCategory.profiles) ? 140 : 110;
            int totalH = stickyCategory.getModules().size() * 16;
            int modY = getModulePanelY(stickyCategory, totalH);

            int availableH = this.height - modY - 10;
            if (availableH < 50) availableH = 50;
            boolean needsScroll = totalH > availableH;
            int visibleH = needsScroll ? availableH : totalH;

            if (mouseX >= modX && mouseX <= modX + modW && mouseY >= modY && mouseY <= modY + visibleH) {
                int relY = (int) (mouseY - modY + modulesScrollY);
                int idx = relY / 16;
                List<Component> modules = stickyCategory.getModules();
                if (idx >= 0 && idx < modules.size()) {
                    Component c = modules.get(idx);
                    if (c instanceof ModuleComponent) {
                        ((ModuleComponent) c).getMod().toggle();
                        return true;
                    }
                }
            }
        }
        return /*? >=1.21.11 {*//*super.mouseClicked(click, doubled)*//*?} else {*/super.mouseClicked(mouseX, mouseY, button)/*?}*/;
    }

    @Override
    public boolean /*? >=1.21.11 {*//*mouseReleased(net.minecraft.client.gui.Click click)*//*?} else {*/mouseReleased(double mouseX, double mouseY, int button)/*?}*/ {
        //? if >=1.21.11 {
        /*double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        *///?}
        if (stickyModule != null) {
            SettingsLayout settingsLayout = stickyCategory != null ? getSettingsLayout(stickyCategory, stickyModule) : null;
            CategoryComponent cat = stickyModule.getParent();
            if (settingsLayout != null) {
                syncSettingOffsets(stickyModule.getSettings());
                cat.setLayoutOverride(
                        settingsLayout.x,
                        settingsLayout.contentStartY - cat.height - stickyModule.getOffset() - 16,
                        settingsLayout.itemWidth,
                        settingsScrollY,
                        settingsLayout.y,
                        settingsLayout.y + settingsLayout.visibleHeight
                );
            }
            try {
                for (Component s : stickyModule.getSettings()) {
                    if (s.mouseReleased(mouseX, mouseY, button)) return true;
                }
            } finally {
                if (settingsLayout != null) {
                    cat.clearLayoutOverride();
                }
            }
        }
        return /*? >=1.21.11 {*//*super.mouseReleased(click)*//*?} else {*/super.mouseReleased(mouseX, mouseY, button)/*?}*/;
    }

    @Override
    public boolean /*? >=1.21.11 {*//*mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double amount)*//*?} else {*/mouseScrolled(double mouseX, double mouseY, double amount)/*?}*/ {
        // 1. Check if hovering settings panel
        if (stickyModule != null && stickyCategory != null) {
            SettingsLayout settingsLayout = getSettingsLayout(stickyCategory, stickyModule);
            if (settingsLayout != null
                    && settingsLayout.needsScroll
                    && mouseX >= settingsLayout.x
                    && mouseX < settingsLayout.x + SETTINGS_PANEL_WIDTH
                    && mouseY >= settingsLayout.y
                    && mouseY < settingsLayout.y + settingsLayout.visibleHeight) {
                settingsScrollY -= (int) (amount * 20);
                if (settingsScrollY > settingsLayout.maxScroll) settingsScrollY = settingsLayout.maxScroll;
                if (settingsScrollY < 0) settingsScrollY = 0;
                return true;
            }
        }

        // 2. Check if hovering modules panel
        if (stickyCategory != null) {
            int modX = stickyCategory.x + stickyCategory.width;
            int modW = (stickyCategory.category == ModuleCategory.profiles) ? 140 : 110;
            int totalH = stickyCategory.getModules().size() * 16;
            int modY = getModulePanelY(stickyCategory, totalH);

            int availableH = this.height - modY - 10;
            if (availableH < 50) availableH = 50;

            boolean needsScroll = totalH > availableH;
            int visibleH = needsScroll ? availableH : totalH;

            if (needsScroll && mouseX >= modX && mouseX < modX + modW && mouseY >= modY && mouseY < modY + visibleH) {
                modulesScrollY -= (int) (amount * 16);
                int maxScroll = Math.max(0, totalH - visibleH);
                if (modulesScrollY > maxScroll) modulesScrollY = maxScroll;
                if (modulesScrollY < 0) modulesScrollY = 0;
                return true;
            }
        }
        return /*? >=1.21.11 {*//*super.mouseScrolled(mouseX, mouseY, horizontalAmount, amount)*//*?} else {*/super.mouseScrolled(mouseX, mouseY, amount)/*?}*/;
    }

    private void updateCascadingState(int mouseX, int mouseY) {
        int catX = 10;
        int catW = 100;

        boolean inRoot = (mouseX >= catX && mouseX < catX + catW);
        if (inRoot) {
            for (CategoryComponent cat : categories) {
                if (mouseY >= cat.y && mouseY < cat.y + cat.height) {
                    if (stickyCategory != cat) {
                        modulesScrollY = 0;
                        settingsScrollY = 0;
                    }
                    stickyCategory = cat;
                    stickyModule = null;
                    return;
                }
            }
        }

        if (stickyCategory != null) {
            int modX = stickyCategory.x + stickyCategory.width;
            int modW = (stickyCategory.category == ModuleCategory.profiles) ? 140 : 110;
            int totalH = stickyCategory.getModules().size() * 16;
            int modY = getModulePanelY(stickyCategory, totalH);

            int availableH = this.height - modY - 10;
            if (availableH < 50) availableH = 50;
            boolean needsScroll = totalH > availableH;
            int visibleH = needsScroll ? availableH : totalH;

            if (mouseX >= modX && mouseX < modX + modW && mouseY >= modY && mouseY < modY + visibleH) {
                int relY = (int) (mouseY - modY + modulesScrollY);
                int idx = relY / 16;
                List<Component> modules = stickyCategory.getModules();
                if (idx >= 0 && idx < modules.size()) {
                    Component c = modules.get(idx);
                    if (c instanceof ModuleComponent nextModule) {
                        if (stickyModule != nextModule) {
                            settingsScrollY = 0;
                        }
                        stickyModule = nextModule;
                    }
                }
                return;
            }

            if (stickyModule != null) {
                SettingsLayout settingsLayout = getSettingsLayout(stickyCategory, stickyModule);
                if (settingsLayout != null
                        && mouseX >= settingsLayout.x
                        && mouseX < settingsLayout.x + SETTINGS_PANEL_WIDTH
                        && mouseY >= settingsLayout.y
                        && mouseY < settingsLayout.y + settingsLayout.visibleHeight) {
                    return;
                }
            }
        }

        if (stickyCategory != null) {
            stickyCategory = null;
            stickyModule = null;
            settingsScrollY = 0;
        }
    }

    public void setTooltip(Text tooltip) {
        if (tooltip == null) {
            clearTooltip();
            return;
        }
        setTooltip(null, tooltip.getString(), null);
    }

    public void setTooltip(String title, String body, String hint) {
        this.tooltipTitle = title;
        this.tooltipBody = body;
        this.tooltipHint = hint;
    }

    private void clearTooltip() {
        this.tooltipTitle = null;
        this.tooltipBody = null;
        this.tooltipHint = null;
    }

    private void renderTooltip(DrawContext context, int mouseX, int mouseY) {
        if ((tooltipTitle == null || tooltipTitle.isEmpty()) && (tooltipBody == null || tooltipBody.isEmpty())) {
            return;
        }

        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        List<String> titleLines = (tooltipTitle != null && !tooltipTitle.isEmpty())
                ? wrapPlain(tooltipTitle, TOOLTIP_MAX_WIDTH - 12)
                : List.of();
        List<String> bodyLines = (tooltipBody != null && !tooltipBody.isEmpty())
                ? wrapPlain(tooltipBody, TOOLTIP_MAX_WIDTH - 12)
                : List.of();
        List<String> hintLines = (tooltipHint != null && !tooltipHint.isEmpty())
                ? wrapPlain(tooltipHint, TOOLTIP_MAX_WIDTH - 12)
                : List.of();

        int maxLineW = 0;
        for (String line : titleLines) maxLineW = Math.max(maxLineW, tr.getWidth(line));
        for (String line : bodyLines) maxLineW = Math.max(maxLineW, tr.getWidth(line));
        for (String line : hintLines) maxLineW = Math.max(maxLineW, tr.getWidth(line));

        int boxW = Math.min(TOOLTIP_MAX_WIDTH, Math.max(90, maxLineW + 12));
        int boxH = 8 + (titleLines.size() + bodyLines.size() + hintLines.size()) * 10;
        if (!titleLines.isEmpty() && !bodyLines.isEmpty()) boxH += 3;
        if (!hintLines.isEmpty()) boxH += 3;

        int boxX = mouseX + 12;
        if (stickyCategory != null && stickyModule != null) {
            SettingsLayout layout = getSettingsLayout(stickyCategory, stickyModule);
            if (layout != null) {
                boxX = layout.x + SETTINGS_PANEL_WIDTH + 6;
                if (boxX + boxW > this.width - 6) {
                    boxX = Math.max(6, layout.x - boxW - 6);
                }
            }
        } else if (boxX + boxW > this.width - 6) {
            boxX = Math.max(6, mouseX - boxW - 10);
        }

        int boxY = Math.max(6, Math.min(mouseY - 6, this.height - boxH - 6));

        context.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xEE10141C);
        GuiRenderBridge.drawBorder(context, boxX, boxY, boxW, boxH, 0xCC189AFF);

        int textY = boxY + 5;
        for (String line : titleLines) {
            context.drawText(tr, line, boxX + 6, textY, 0xFF55CCFF, true);
            textY += 10;
        }
        if (!titleLines.isEmpty() && !bodyLines.isEmpty()) {
            textY += 3;
        }
        for (String line : bodyLines) {
            context.drawText(tr, line, boxX + 6, textY, 0xFFE6EDF3, true);
            textY += 10;
        }
        if (!hintLines.isEmpty()) {
            textY += 3;
            for (String line : hintLines) {
                context.drawText(tr, line, boxX + 6, textY, 0xFF8B949E, true);
                textY += 10;
            }
        }
    }

    @Override
    public boolean /*? >=1.21.11 {*//*charTyped(net.minecraft.client.input.CharInput input)*//*?} else {*/charTyped(char chr, int modifiers)/*?}*/ {
        //? if >=1.21.11 {
        /*String inputText = input.asString();
        char chr = inputText.isEmpty() ? 0 : inputText.charAt(0);
        int modifiers = input.modifiers();
        *///?}
        if (stickyModule != null) {
            for (Component s : stickyModule.getSettings()) {
                if (s instanceof StringComponent) {
                    if (((StringComponent) s).charTyped(chr, modifiers)) return true;
                }
            }
        }
        return /*? >=1.21.11 {*//*super.charTyped(input)*//*?} else {*/super.charTyped(chr, modifiers)/*?}*/;
    }

    @Override
    public boolean /*? >=1.21.11 {*//*keyPressed(net.minecraft.client.input.KeyInput input)*//*?} else {*/keyPressed(int keyCode, int scanCode, int modifiers)/*?}*/ {
        //? if >=1.21.11 {
        /*int keyCode = input.key();
        int scanCode = input.scancode();
        int modifiers = input.modifiers();
        *///?}
        if (stickyModule != null) {
            for (Component s : stickyModule.getSettings()) {
                if (s.keyPressed(keyCode, scanCode, modifiers)) return true;
            }
        }
        return /*? >=1.21.11 {*//*super.keyPressed(input)*//*?} else {*/super.keyPressed(keyCode, scanCode, modifiers)/*?}*/;
    }

    @Override
    public void removed() {
        for (CategoryComponent category : categories) {
            for (Component entry : category.getModules()) {
                if (entry instanceof ModuleComponent module) {
                    module.getSettings().forEach(Component::onGuiClosed);
                }
            }
        }
        settingsScrollY = 0;
        super.removed();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private SettingsLayout getSettingsLayout(CategoryComponent category, ModuleComponent module) {
        boolean hasContent = module.hasSettings() || (module.getDescription() != null && !module.getDescription().isEmpty());
        if (!hasContent) {
            return null;
        }

        int modX = category.x + category.width;
        int modW = (category.category == ModuleCategory.profiles) ? 140 : 110;
        int totalH = category.getModules().size() * 16;
        int modY = getModulePanelY(category, totalH);
        if (modY < 5) {
            modY = 5;
        }

        int modItemY = modY + category.getModules().indexOf(module) * 16 - modulesScrollY;
        int setX = modX + modW;
        int setY = Math.max(modItemY, modY);

        int descH = 0;
        if (module.getDescription() != null && !module.getDescription().isEmpty()) {
            int lines = wrapDescription(module.getDescription(), SETTINGS_PANEL_WIDTH - SCROLLBAR_WIDTH - 10).size();
            descH = (lines * 10) + 6;
        }

        int settingsHeight = descH;
        for (Component s : module.getSettings()) {
            settingsHeight += s.getHeight();
        }
        if (settingsHeight == 0) {
            return null;
        }

        int maxScreenH = Math.max(60, this.height - 12);
        if (setY + settingsHeight > this.height - 6) {
            setY = Math.max(6, this.height - settingsHeight - 6);
        }

        int availableH = Math.max(60, this.height - setY - 6);
        boolean needsScroll = settingsHeight > availableH;
        int visibleHeight = needsScroll ? Math.min(availableH, maxScreenH) : settingsHeight;
        int maxScroll = Math.max(0, settingsHeight - visibleHeight);
        int itemWidth = needsScroll ? SETTINGS_PANEL_WIDTH - SCROLLBAR_WIDTH : SETTINGS_PANEL_WIDTH;

        return new SettingsLayout(setX, setY, settingsHeight, visibleHeight, setY + descH, needsScroll, maxScroll, itemWidth);
    }

    private static void syncSettingOffsets(List<Component> settings) {
        int runningOffset = 16;
        for (Component s : settings) {
            s.setOffset(runningOffset);
            runningOffset += s.getHeight();
        }
    }

    private static List<String> wrapDescription(String description, int wrapWidth) {
        if (description == null || description.isEmpty()) {
            return List.of();
        }
        return wrapPlain("§7" + description, wrapWidth);
    }

    private static List<String> wrapPlain(String text, int wrapWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        for (OrderedText ot : tr.wrapLines(Text.of(text), Math.max(40, wrapWidth))) {
            StringBuilder sb = new StringBuilder();
            ot.accept((index, style, codePoint) -> {
                sb.appendCodePoint(codePoint);
                return true;
            });
            lines.add(sb.toString());
        }
        return lines;
    }

    private int getModulePanelY(CategoryComponent cat, int totalH) {
        int modY = cat.y;
        int availableBelow = this.height - modY - 10;

        if (totalH <= availableBelow) return modY;

        if (totalH <= this.height - 20) {
            return this.height - totalH - 10;
        }

        if (availableBelow < 150) {
            return 10;
        }

        return modY;
    }
}
