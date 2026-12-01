package net.optifine.shaders.uniform;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.Arrays;
import java.nio.FloatBuffer;
import net.optifine.shaders.backend.ShaderUniformBackend;
import net.optifine.shaders.backend.ShaderBackends;

public abstract class ShaderUniformBase {
    private String name;
    private int program = 0;
    private int programIndex;
    private Int2IntOpenHashMap programIndexes;
    private int[] locations = new int[]{-1};
    private boolean[] validatedUploads = new boolean[]{false};
    private ShaderUniformBackend backend;
    private float[] floatValue;
    private int[] intValue;
    private static final int LOCATION_UNDEFINED = -1;
    private static final int LOCATION_UNKNOWN = Integer.MIN_VALUE;

    public ShaderUniformBase(String name) {
        this.name = name;
    }

    public void setProgram(int program) {
        this.setProgram(program, null);
    }

    public void setProgram(int program, ShaderUniformBackend backend) {
        this.backend = backend;
        if (this.program != program) {
            this.program = program;
            this.programIndex = this.getProgramIndex(program);
            this.expandLocations();
            this.onProgramSet(program);
        }
    }

    private void expandLocations() {
        if (this.programIndex >= this.locations.length) {
            int[] locationsNew = new int[this.locations.length * 2];
            Arrays.fill(locationsNew, Integer.MIN_VALUE);
            System.arraycopy(this.locations, 0, locationsNew, 0, this.locations.length);
            this.locations = locationsNew;
            this.validatedUploads = Arrays.copyOf(this.validatedUploads, locationsNew.length);
        }
    }

    private int getProgramIndex(int program) {
        if (program == 0) {
            return 0;
        }
        if (this.programIndexes == null) {
            this.programIndexes = new Int2IntOpenHashMap(8);
        }
        int index = this.programIndexes.get(program);
        if (index == 0) {
            index = this.programIndexes.size() + 1;
            this.programIndexes.put(program, index);
        }
        return index;
    }

    protected final int getProgramIndex() {
        return this.programIndex;
    }

    protected abstract void onProgramSet(int var1);

    public String getName() {
        return this.name;
    }

    public int getProgram() {
        return this.program;
    }

    public int getLocation() {
        if (this.program <= 0) {
            return -1;
        }

        int location = this.locations[this.programIndex];
        if (location == Integer.MIN_VALUE) {
            location = this.backend().location(this.program, this.name);
            this.locations[this.programIndex] = location;
        }

        return location;
    }

    public boolean isDefined() {
        return this.getLocation() >= 0;
    }

    public void disable() {
        this.locations[this.programIndex] = -1;
    }

    public void reset() {
        this.program = 0;
        this.programIndex = 0;
        this.programIndexes = null;
        this.locations = new int[]{-1};
        this.validatedUploads = new boolean[]{false};
        this.backend = null;
        this.resetValue();
    }

    protected abstract void resetValue();

    private ShaderUniformBackend backend() {
        if (this.backend == null) this.backend = ShaderBackends.get().uniforms(this.program);
        return this.backend;
    }

    protected void checkGLError() {
        // Type and location are stable for a linked program. Checking each changed value
        // serializes the OpenGL command stream; frame/stage checks still report later errors.
        if (!this.validatedUploads[this.programIndex] || Boolean.getBoolean("optifine.shaders.checkUniformErrors")) {
            this.validatedUploads[this.programIndex] = true;
            if (this.backend().checkError(this.name) != 0) this.disable();
        }
    }

    protected final void flushRenderBuffers() { this.backend().flush(); }

    protected final void uploadFloat(int location, float[] values) { this.backend().uploadFloat(this.name, location, values); }
    protected final void uploadFloat(int location, float value) {
        if (this.floatValue == null) this.floatValue = new float[1];
        this.floatValue[0] = value;
        this.uploadFloat(location, this.floatValue);
    }
    protected final void uploadInt(int location, int[] values) { this.backend().uploadInt(this.name, location, values); }
    protected final void uploadInt(int location, int value) {
        if (this.intValue == null) this.intValue = new int[1];
        this.intValue[0] = value;
        this.uploadInt(location, this.intValue);
    }
    protected final void uploadMatrix(int location, int size, boolean transpose, FloatBuffer matrix) {
        this.backend().uploadMatrix(this.name, location, size, transpose, matrix);
    }

    @Override
    public String toString() {
        return this.name;
    }
}
