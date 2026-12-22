package net.caffeinemc.mods.sodium.client.gui.prompt;

import net.caffeinemc.mods.sodium.client.gui.ButtonTheme;
import net.caffeinemc.mods.sodium.client.gui.Colors;
import net.caffeinemc.mods.sodium.client.gui.Layout;
import net.caffeinemc.mods.sodium.client.gui.widgets.AbstractWidget;
import net.caffeinemc.mods.sodium.client.gui.widgets.FlatButtonWidget;
import net.caffeinemc.mods.sodium.client.util.Dim2i;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class ScreenPrompt implements GuiEventListener, Renderable {
    public static final int PROMPT_WIDTH = 320;
    public static final int PROMPT_HEIGHT = 190;
    private static final int BUTTON_MARGIN = 4;
    private static final int CLOSE_BUTTON_WIDTH = 80;
    private static final int ACTION_BUTTON_WIDTH = 110;

    private static final ButtonTheme PROMPT_THEME = new ButtonTheme(Colors.FOREGROUND, Colors.FOREGROUND, Colors.FOREGROUND, 0xff393939, 0xff2b2b2b, 0xff2b2b2b);

    private final ScreenPromptable parent;
    private final List<FormattedText> text;

    private final Action action;

    private FlatButtonWidget closeButton, actionButton;

    private final int width, minimumHeight;
    private int height;

    public ScreenPrompt(ScreenPromptable parent, List<FormattedText> text, int width, int height, Action action) {
        this.parent = parent;
        this.text = text;

        this.width = width;
        this.minimumHeight = height;
        this.height = height;

        this.action = action;
    }

    public void init() {
        var parentDimensions = this.parent.getDimensions();

        // Translations and resource-pack fonts can change the number of wrapped lines.
        var font = Minecraft.getInstance().font;
        int textMaxWidth = this.width - Layout.INNER_MARGIN * 2;
        int textHeight = 0;
        for (var paragraph : this.text) {
            textHeight += font.split(paragraph, textMaxWidth).size() * (font.lineHeight + Layout.TEXT_LINE_SPACING);
            textHeight += Layout.TEXT_PARAGRAPH_SPACING;
        }
        this.height = Math.max(this.minimumHeight,
                Layout.INNER_MARGIN + textHeight + Layout.BUTTON_SHORT + BUTTON_MARGIN);

        int boxX = parentDimensions.getCenterX() - (this.width / 2);
        int boxY = parentDimensions.getCenterY() - (this.height / 2);

        int buttonY = (boxY + this.height) - Layout.BUTTON_SHORT - BUTTON_MARGIN;
        int closeX = (boxX + this.width) - CLOSE_BUTTON_WIDTH - BUTTON_MARGIN;
        int actionX = closeX - ACTION_BUTTON_WIDTH - BUTTON_MARGIN;

        this.closeButton = new FlatButtonWidget(new Dim2i(closeX, buttonY, CLOSE_BUTTON_WIDTH, Layout.BUTTON_SHORT), Component.translatable("sodium.options.buttons.close"), this::close, true, false, PROMPT_THEME);

        this.actionButton = new FlatButtonWidget(new Dim2i(actionX, buttonY, ACTION_BUTTON_WIDTH, Layout.BUTTON_SHORT), this.action.label, this::runAction, true, false, PROMPT_THEME);
    }

    public void extractRenderState(GuiGraphicsExtractor graphics) {
        var parentDimensions = this.parent.getDimensions();

        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0x70090909);

        int boxX = parentDimensions.getCenterX() - (this.width / 2);
        int boxY = parentDimensions.getCenterY() - (this.height / 2);

        graphics.fill(boxX, boxY, boxX + this.width, boxY + this.height, 0xFF171717);
        graphics.outline(boxX, boxY, this.width, this.height, 0xFF121212);


        int textX = boxX + Layout.INNER_MARGIN;
        int textY = boxY + Layout.INNER_MARGIN;

        int textMaxWidth = this.width - (Layout.INNER_MARGIN * 2);

        var font = Minecraft.getInstance().font;

        for (var paragraph : this.text) {
            var formatted = font.split(paragraph, textMaxWidth);

            for (var line : formatted) {
                graphics.text(font, line, textX, textY, Colors.FOREGROUND, true);
                textY += font.lineHeight + Layout.TEXT_LINE_SPACING;
            }

            textY += Layout.TEXT_PARAGRAPH_SPACING;
        }

        for (var button : this.getWidgets()) {
            button.extractRenderState(graphics);
        }
    }

    @NonNull
    public List<AbstractWidget> getWidgets() {
        return List.of(this.actionButton, this.closeButton);
    }

    @Override
    public void setFocused(boolean focused) {
        if (focused) {
            this.parent.setPrompt(this);
        } else {
            this.parent.setPrompt(null);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (var widget : this.getWidgets()) {
            if (widget.mouseClicked(event, doubleClick)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            this.close();
            return true;
        }

        return GuiEventListener.super.keyPressed(event);
    }

    @Override
    public boolean isFocused() {
        return this.parent.getPrompt() == this;
    }

    private void close() {
        this.parent.setPrompt(null);
    }

    private void runAction() {
        this.action.runnable.run();
        this.close();
    }

    public record Action(Component label, Runnable runnable) {

    }
}
