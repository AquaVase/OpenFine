package net.optifine.shaders.backend;

import com.mojang.blaze3d.systems.RenderSystem;

import net.optifine.Config;
import net.optifine.render.*;
import net.optifine.shaders.Shaders;
import net.optifine.util.LockCounter;

import java.util.Arrays;

/** Shared semantic state and locks. This class owns no OpenGL or Vulkan objects. */
public final class ShaderRenderState {
    private static final ShaderRenderState.BlendState[] BLEND = new ShaderRenderState.BlendState[8];
    private static final ShaderRenderState.DepthState DEPTH = new ShaderRenderState.DepthState();
    private static final ShaderRenderState.CullState CULL = new ShaderRenderState.CullState();
    private static final ShaderRenderState.ScissorState SCISSOR =
            new ShaderRenderState.ScissorState();
    private static final int[] COLOR_MASK = new int[8];
    private static boolean alphaTest = false;
    private static int alphaTestFunc = 519;
    private static float alphaTestRef = 0.0F;
    private static LockCounter alphaLock = new LockCounter();
    private static GlAlphaState alphaLockState = new GlAlphaState();
    private static LockCounter blendLock = new LockCounter();
    private static GlBlendState blendLockState = new GlBlendState();
    private static LockCounter cullLock = new LockCounter();
    private static GlCullState cullLockState = new GlCullState();
    private static LockCounter depthLock = new LockCounter();
    private static GlDepthState depthLockState = new GlDepthState();
    private static LockCounter scissorLock = new LockCounter();
    private static GlScissorState scissorLockState = new GlScissorState();
    private static final ShaderRenderState.BlendState BLEND_SINGLE =
            new ShaderRenderState.BlendState();
    private static long colorStateVersion;

    /**
     * Discard semantic state after its owning device has been closed; issues no native commands.
     */
    static void resetDeviceState() {
        Arrays.setAll(BLEND, i -> new BlendState());
        Arrays.fill(COLOR_MASK, 15);
        BLEND_SINGLE.mode.enabled = false;
        BLEND_SINGLE.srcRgb = BLEND_SINGLE.srcAlpha = 1;
        BLEND_SINGLE.dstRgb = BLEND_SINGLE.dstAlpha = 0;
        BLEND_SINGLE.modeRgb = BLEND_SINGLE.modeAlpha = 32774;
        DEPTH.mode.enabled = false;
        DEPTH.mask = true;
        DEPTH.func = 513;
        CULL.enable.enabled = false;
        CULL.mode = 1029;
        SCISSOR.mode.enabled = false;
        alphaTest = false;
        alphaTestFunc = 519;
        alphaTestRef = 0.0F;
        alphaLock = new LockCounter();
        alphaLockState = new GlAlphaState();
        blendLock = new LockCounter();
        blendLockState = new GlBlendState();
        cullLock = new LockCounter();
        cullLockState = new GlCullState();
        depthLock = new LockCounter();
        depthLockState = new GlDepthState();
        scissorLock = new LockCounter();
        scissorLockState = new GlScissorState();
        colorStateVersion++;
    }

    private static ShaderStateDriver driver() {
        return ShaderBackends.get().state();
    }

    public static long getColorStateVersion() {
        return colorStateVersion;
    }

    public static void disableAlphaTest() {
        if (alphaLock.isLocked()) {
            alphaLockState.setDisabled();
        } else {
            alphaTest = false;
            applyAlphaTest();
        }
    }

    public static void enableAlphaTest() {
        if (alphaLock.isLocked()) {
            alphaLockState.setEnabled();
        } else {
            alphaTest = true;
            applyAlphaTest();
        }
    }

    public static void alphaFunc(int func, float ref) {
        if (alphaLock.isLocked()) {
            alphaLockState.setFuncRef(func, ref);
        } else {
            alphaTestFunc = func;
            alphaTestRef = ref;
            applyAlphaTest();
        }
    }

    public static void applyAlphaTest() {
        if (Config.isShaders()) {
            if (alphaTest && alphaTestFunc == 516) {
                Shaders.uniform_alphaTestRef.setValue(alphaTestRef);
            } else {
                Shaders.uniform_alphaTestRef.setValue(0.0F);
            }
        }
    }

    public static void _disableScissorTest() {
        RenderSystem.assertOnRenderThread();
        if (scissorLock.isLocked()) {
            scissorLockState.setEnabled(false);
        } else {
            SCISSOR.mode.disable();
        }
    }

    public static void _enableScissorTest() {
        RenderSystem.assertOnRenderThread();
        if (scissorLock.isLocked()) {
            scissorLockState.setEnabled(true);
        } else {
            SCISSOR.mode.enable();
        }
    }

    public static void _scissorBox(int x, int y, int width, int height) {
        RenderSystem.assertOnRenderThread();
        if (scissorLock.isLocked()) {
            scissorLockState.setBox(x, y, width, height);
        } else {

            driver().scissor(x, y, width, height);
        }
    }

    public static void _disableDepthTest() {
        RenderSystem.assertOnRenderThread();
        if (depthLock.isLocked()) {
            depthLockState.setEnabled(false);
        } else {
            DEPTH.mode.disable();
        }
    }

    public static void _enableDepthTest() {
        RenderSystem.assertOnRenderThread();
        if (depthLock.isLocked()) {
            depthLockState.setEnabled(true);
        } else {
            DEPTH.mode.enable();
        }
    }

    public static void _depthFunc(int func) {
        RenderSystem.assertOnRenderThread();
        if (depthLock.isLocked()) {
            depthLockState.setFunc(func);
        } else {
            if (func != DEPTH.func) {
                DEPTH.func = func;

                driver().depthFunction(func);
            }
        }
    }

    public static void _depthMask(boolean mask) {
        RenderSystem.assertOnRenderThread();
        if (depthLock.isLocked()) {
            depthLockState.setMask(mask);
        } else {
            if (mask != DEPTH.mask) {
                DEPTH.mask = mask;

                driver().depthMask(mask);
            }
        }
    }

    public static void _disableBlend(int index) {
        setBlendEnabled(index, false);
    }

    public static void _enableBlend(int index) {
        setBlendEnabled(index, true);
    }

    private static void setBlendEnabled(int index, boolean enabled) {
        RenderSystem.assertOnRenderThread();
        if (blendLock.isLocked()) {
            blendLockState.setEnabled(enabled);
            return;
        }
        if (index == 0) BLEND_SINGLE.mode.enabled = enabled;
        applyBlendEnabled(index, enabled);
    }

    private static void applyBlendEnabled(int index, boolean enabled) {
        if (BLEND[index].mode.enabled == enabled) return;
        BLEND[index].mode.enabled = enabled;
        colorStateVersion++;

        driver().blendEnabled(index, enabled);
    }

    public static void _disableBlend() {
        setGlobalBlendEnabled(false);
    }

    public static void _enableBlend() {
        setGlobalBlendEnabled(true);
    }

    private static void setGlobalBlendEnabled(boolean enabled) {
        RenderSystem.assertOnRenderThread();
        if (blendLock.isLocked()) {
            blendLockState.setEnabled(enabled);
            return;
        }
        BLEND_SINGLE.mode.enabled = enabled;
        boolean changed = false;
        for (BlendState state : BLEND) {
            changed |= state.mode.enabled != enabled;
            state.mode.enabled = enabled;
        }
        if (!changed) return;
        colorStateVersion++;

        driver().blendEnabled(-1, enabled);
    }

    public static void blendFunc(int srcFactor, int dstFactor) {
        _blendFuncSeparate(srcFactor, dstFactor, srcFactor, dstFactor);
    }

    public static void _blendFuncSeparate(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        RenderSystem.assertOnRenderThread();
        if (blendLock.isLocked()) {
            blendLockState.setFactors(srcRgb, dstRgb, srcAlpha, dstAlpha);
            return;
        }
        setBlendFactors(BLEND_SINGLE, srcRgb, dstRgb, srcAlpha, dstAlpha);
        boolean changed = false;
        for (BlendState state : BLEND)
            changed |= setBlendFactors(state, srcRgb, dstRgb, srcAlpha, dstAlpha);
        if (Config.isShaders())
            Shaders.uniform_blendFunc.setValue(srcRgb, dstRgb, srcAlpha, dstAlpha);
        if (changed) driver().blendFactors(-1, srcRgb, dstRgb, srcAlpha, dstAlpha);
    }

    private static boolean setBlendFactors(
            BlendState state, int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        if (state.srcRgb == srcRgb
                && state.dstRgb == dstRgb
                && state.srcAlpha == srcAlpha
                && state.dstAlpha == dstAlpha) return false;
        state.srcRgb = srcRgb;
        state.dstRgb = dstRgb;
        state.srcAlpha = srcAlpha;
        state.dstAlpha = dstAlpha;
        colorStateVersion++;
        return true;
    }

    public static void blendFuncSeparateIndexed(
            int index, int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        RenderSystem.assertOnRenderThread();
        if (blendLock.isLocked()) return;
        boolean changed = setBlendFactors(BLEND[index], srcRgb, dstRgb, srcAlpha, dstAlpha);
        if (index == 0) {
            setBlendFactors(BLEND_SINGLE, srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (Config.isShaders())
                Shaders.uniform_blendFunc.setValue(srcRgb, dstRgb, srcAlpha, dstAlpha);
        }
        if (changed) driver().blendFactors(index, srcRgb, dstRgb, srcAlpha, dstAlpha);
    }

    public static void _blendEquationSeparate(int modeRgb, int modeAlpha) {
        RenderSystem.assertOnRenderThread();
        BLEND_SINGLE.modeRgb = modeRgb;
        BLEND_SINGLE.modeAlpha = modeAlpha;
        boolean changed = false;
        for (BlendState state : BLEND) {
            changed |= state.modeRgb != modeRgb || state.modeAlpha != modeAlpha;
            state.modeRgb = modeRgb;
            state.modeAlpha = modeAlpha;
        }
        if (changed) {
            colorStateVersion++;
            driver().blendEquation(-1, modeRgb, modeAlpha);
        }
    }

    public static void blendEquationSeparateIndexed(int index, int modeRgb, int modeAlpha) {
        RenderSystem.assertOnRenderThread();
        if (index == 0) {
            BLEND_SINGLE.modeRgb = modeRgb;
            BLEND_SINGLE.modeAlpha = modeAlpha;
        }
        if (BLEND[index].modeRgb == modeRgb && BLEND[index].modeAlpha == modeAlpha) return;
        BLEND[index].modeRgb = modeRgb;
        BLEND[index].modeAlpha = modeAlpha;
        colorStateVersion++;
        driver().blendEquation(index, modeRgb, modeAlpha);
    }

    public static void applyPipelineColorState(
            com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline) {
        var states = pipeline.getColorTargetStates();
        for (int i = 0; i < states.size(); i++) {
            var state = states.get(i);
            if (state == null) continue; // As in GL, unspecified attachments retain their state.
            if (state.blendFunction().isPresent()) {
                var blend = state.blendFunction().get();
                _enableBlend(i);
                blendFuncSeparateIndexed(
                        i,
                        LegacyPipelineState.encode(blend.color().sourceFactor()),
                        LegacyPipelineState.encode(blend.color().destFactor()),
                        LegacyPipelineState.encode(blend.alpha().sourceFactor()),
                        LegacyPipelineState.encode(blend.alpha().destFactor()));
                blendEquationSeparateIndexed(
                        i,
                        LegacyPipelineState.encode(blend.color().op()),
                        LegacyPipelineState.encode(blend.alpha().op()));
            } else _disableBlend(i);
            _colorMask(i, state.writeMask());
        }
        if (Config.isShaders() && Shaders.activeProgramID > 0 && !Shaders.isShadowPass) {
            setBlendsIndexed(Shaders.activeProgram.getBlendStatesIndexed());
        }
    }

    public static int getColorMask(int index) {
        return COLOR_MASK[index];
    }

    public static GlBlendState getBlendState(int index) {
        BlendState state = BLEND[index];
        return new GlBlendState(
                state.mode.enabled, state.srcRgb, state.dstRgb, state.srcAlpha, state.dstAlpha);
    }

    public static int getBlendEquation(int index, boolean alpha) {
        return alpha ? BLEND[index].modeAlpha : BLEND[index].modeRgb;
    }

    public static void _enableCull() {
        RenderSystem.assertOnRenderThread();
        if (cullLock.isLocked()) {
            cullLockState.setEnabled();
        } else {
            CULL.enable.enable();
        }
    }

    public static void _disableCull() {
        RenderSystem.assertOnRenderThread();
        if (cullLock.isLocked()) {
            cullLockState.setDisabled();
        } else {
            CULL.enable.disable();
        }
    }

    public static void _colorMask(int writeMask) {
        RenderSystem.assertOnRenderThread();

        for (int i = 0; i < COLOR_MASK.length; i++) {
            if (writeMask != COLOR_MASK[i]) {
                COLOR_MASK[i] = writeMask;
                colorStateVersion++;

                driver().colorMask(i, writeMask);
            }
        }
    }

    public static void _colorMask(int index, int writeMask) {
        RenderSystem.assertOnRenderThread();
        if (writeMask != COLOR_MASK[index]) {
            COLOR_MASK[index] = writeMask;
            colorStateVersion++;

            driver().colorMask(index, writeMask);
        }
    }

    public static void lockAlpha(GlAlphaState stateNew) {
        if (!alphaLock.isLocked()) {
            getAlphaState(alphaLockState);
            if (stateNew != null) {
                setAlphaState(stateNew);
            }

            alphaLock.lock();
        }
    }

    public static void unlockAlpha() {
        if (alphaLock.unlock()) {
            setAlphaState(alphaLockState);
        }
    }

    public static void getAlphaState(GlAlphaState state) {
        if (alphaLock.isLocked()) {
            state.setState(alphaLockState);
        } else {
            state.setState(alphaTest, alphaTestFunc, alphaTestRef);
        }
    }

    public static void setAlphaState(GlAlphaState state) {
        if (alphaLock.isLocked()) {
            alphaLockState.setState(state);
        } else {
            alphaTest = state.isEnabled();
            alphaFunc(state.getFunc(), state.getRef());
        }
    }

    public static void lockBlend(GlBlendState stateNew) {
        if (!blendLock.isLocked()) {
            getBlendState(blendLockState);
            if (stateNew != null) {
                setBlendState(stateNew);
            }

            blendLock.lock();
        }
    }

    public static void unlockBlend() {
        if (blendLock.unlock()) {
            setBlendState(blendLockState);
        }
    }

    public static void getBlendState(GlBlendState gbs) {
        if (blendLock.isLocked()) {
            gbs.setState(blendLockState);
        } else {
            ShaderRenderState.BlendState blend = BLEND_SINGLE;
            gbs.setState(
                    blend.mode.enabled, blend.srcRgb, blend.dstRgb, blend.srcAlpha, blend.dstAlpha);
        }
    }

    public static void setBlendState(GlBlendState gbs) {
        if (blendLock.isLocked()) {
            blendLockState.setState(gbs);
        } else {
            setGlobalBlendEnabled(gbs.isEnabled());
            if (!gbs.isSeparate()) {
                blendFunc(gbs.getSrcFactor(), gbs.getDstFactor());
            } else {
                _blendFuncSeparate(
                        gbs.getSrcFactor(),
                        gbs.getDstFactor(),
                        gbs.getSrcFactorAlpha(),
                        gbs.getDstFactorAlpha());
            }
        }
    }

    public static void lockCull(GlCullState stateNew) {
        if (!cullLock.isLocked()) {
            getCullState(cullLockState);
            if (stateNew != null) {
                setCullState(stateNew);
            }

            cullLock.lock();
        }
    }

    public static void unlockCull() {
        if (cullLock.unlock()) {
            setCullState(cullLockState);
        }
    }

    public static void getCullState(GlCullState state) {
        if (cullLock.isLocked()) {
            state.setState(cullLockState);
        } else {
            state.setState(CULL.enable.enabled, CULL.mode);
        }
    }

    public static void setCullState(GlCullState state) {
        if (cullLock.isLocked()) {
            cullLockState.setState(state);
        } else {
            CULL.enable.setEnabled(state.isEnabled());
            CULL.mode = state.getMode();
        }
    }

    public static void lockDepth(GlDepthState stateNew) {
        if (!depthLock.isLocked()) {
            getDepthState(depthLockState);
            if (stateNew != null) {
                setDepthState(stateNew);
            }

            depthLock.lock();
        }
    }

    public static void unlockDepth() {
        if (depthLock.unlock()) {
            setDepthState(depthLockState);
        }
    }

    public static void getDepthState(GlDepthState state) {
        if (depthLock.isLocked()) {
            state.setState(depthLockState);
        } else {
            state.setState(DEPTH.mode.enabled, DEPTH.mask, DEPTH.func);
        }
    }

    public static void setDepthState(GlDepthState state) {
        if (depthLock.isLocked()) {
            depthLockState.setState(state);
        } else {
            DEPTH.mode.setEnabled(state.isEnabled());
            _depthMask(state.isMask());
            _depthFunc(state.getFunc());
        }
    }

    public static void lockScissor(GlScissorState stateNew) {
        if (!scissorLock.isLocked()) {
            scissorLockState.setEnabled(SCISSOR.mode.enabled);
            scissorLockState.clearBox();
            if (stateNew != null) {
                setScissorState(stateNew);
            }

            scissorLock.lock();
        }
    }

    public static void unlockScissor() {
        if (scissorLock.unlock()) {
            setScissorState(scissorLockState);
        }
    }

    public static void setScissorState(GlScissorState state) {
        if (scissorLock.isLocked()) {
            scissorLockState.setState(state);
        } else {
            SCISSOR.mode.setEnabled(state.isEnabled());
            if (state.isBoxSet()) {

                driver().scissor(state.getX(), state.getY(), state.getWidth(), state.getHeight());
            }
        }
    }

    public static void applyCurrentBlend() {
        setGlobalBlendEnabled(BLEND_SINGLE.mode.enabled);
        _blendFuncSeparate(
                BLEND_SINGLE.srcRgb,
                BLEND_SINGLE.dstRgb,
                BLEND_SINGLE.srcAlpha,
                BLEND_SINGLE.dstAlpha);
        _blendEquationSeparate(BLEND_SINGLE.modeRgb, BLEND_SINGLE.modeAlpha);
    }

    public static void setBlendsIndexed(GlBlendState[] blends) {
        if (blends == null) return;
        for (int i = 0; i < blends.length; i++) {
            GlBlendState state = blends[i];
            if (state == null) continue;
            applyBlendEnabled(i, state.isEnabled());
            boolean changed =
                    setBlendFactors(
                            BLEND[i],
                            state.getSrcFactor(),
                            state.getDstFactor(),
                            state.getSrcFactorAlpha(),
                            state.getDstFactorAlpha());
            if (changed) {
                driver().blendFactors(
                                i,
                                state.getSrcFactor(),
                                state.getDstFactor(),
                                state.getSrcFactorAlpha(),
                                state.getDstFactorAlpha());
            }
        }
    }

    public static boolean _isBlendEnabled(int index) {
        RenderSystem.assertOnRenderThread();
        return BLEND[index].mode.enabled;
    }

    private static class BlendState {
        public final ShaderRenderState.BooleanState mode = new ShaderRenderState.BooleanState(3042);
        public int srcRgb = 1;
        public int dstRgb = 0;
        public int modeRgb = 32774;
        public int srcAlpha = 1;
        public int dstAlpha = 0;
        public int modeAlpha = 32774;
    }

    private static class DepthState {
        public final ShaderRenderState.BooleanState mode = new ShaderRenderState.BooleanState(2929);
        public boolean mask = true;
        public int func = 513;
    }

    private static class CullState {
        public final ShaderRenderState.BooleanState enable =
                new ShaderRenderState.BooleanState(2884);
        public int mode = 1029;
    }

    private static class ScissorState {
        public final ShaderRenderState.BooleanState mode = new ShaderRenderState.BooleanState(3089);
    }

    private static class BooleanState {
        private final int capability;
        private boolean enabled;

        BooleanState(int capability) {
            this.capability = capability;
        }

        void enable() {
            this.setEnabled(true);
        }

        void disable() {
            this.setEnabled(false);
        }

        void setEnabled(boolean enabled) {
            RenderSystem.assertOnRenderThread();
            if (this.enabled != enabled) {
                this.enabled = enabled;
                driver().enable(this.capability, enabled);
            }
        }
    }

    static {
        Arrays.fill(COLOR_MASK, 15);
        Arrays.setAll(BLEND, i -> new BlendState());
    }
}
