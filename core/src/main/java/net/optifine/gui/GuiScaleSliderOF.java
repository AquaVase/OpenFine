package net.optifine.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Apply on release so resizing the GUI cannot interrupt a mouse drag. */
public class GuiScaleSliderOF extends AbstractSliderButton implements IOptionControl {
    private final Options options;
    private final int maxScale;

    public GuiScaleSliderOF(Options options, int x, int y, int width) {
        super(x, y, width, 20, Component.empty(), 0.0);
        this.options = options;
        Minecraft minecraft = Minecraft.getInstance();
        this.maxScale = Math.max(1, minecraft.getWindow().calculateScale(0, minecraft.isEnforceUnicode()));
        this.value = (double)Math.clamp(options.guiScale().get(), 0, this.maxScale) / this.maxScale;
        this.updateMessage();
    }

    private int selectedScale() {
        return (int)Math.round(this.value * this.maxScale);
    }

    @Override
    protected void updateMessage() {
        int scale = this.selectedScale();
        Component label = scale == 0 ? Component.translatable("options.guiScale.auto") : Component.literal(Integer.toString(scale));
        this.setMessage(Options.genericValueLabel(this.options.guiScale().getCaption(), label));
    }

    @Override
    protected void applyValue() {
        // AbstractSliderButton updates the preview; commit only after the interaction finishes.
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        super.onRelease(event);
        if (event.button() == org.lwjgl.sdl.SDLMouse.SDL_BUTTON_LEFT) this.commitValue();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.active && this.canChangeValue && (event.isLeft() || event.isRight())) {
            int scale = Math.clamp(this.selectedScale() + (event.isLeft() ? -1 : 1), 0, this.maxScale);
            this.setValue((double)scale / this.maxScale);
            this.commitValue();
            return true;
        }
        return super.keyPressed(event);
    }

    private void commitValue() {
        int scale = this.selectedScale();
        if (this.options.guiScale().get() != scale) {
            this.options.guiScale().set(scale);
            this.options.save();
        }
    }

    @Override
    public OptionInstance<Integer> getControlOption() {
        return this.options.guiScale();
    }
}
