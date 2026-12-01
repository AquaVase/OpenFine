package net.optifine.shaders.uniform;

import org.joml.Vector3f;

public class ShaderUniform3f extends ShaderUniformBase {
    private float[][] programValues;
    private static final float VALUE_UNKNOWN = -Float.MAX_VALUE;

    public ShaderUniform3f(String name) {
        super(name);
        this.resetValue();
    }

    public void setValue(Vector3f vec) {
        this.setValue(vec.x, vec.y, vec.z);
    }

    public void setValue(float v0, float v1, float v2) {
        int program = this.getProgramIndex();
        float[] valueOld = this.programValues[program];
        if (valueOld[0] != v0 || valueOld[1] != v1 || valueOld[2] != v2) {
            valueOld[0] = v0;
            valueOld[1] = v1;
            valueOld[2] = v2;
            int location = this.getLocation();
            if (location >= 0) {
                flushRenderBuffers();
                this.uploadFloat(location, valueOld);
                this.checkGLError();
            }
        }
    }

    public float[] getValue() {
        int program = this.getProgramIndex();
        return this.programValues[program];
    }

    @Override
    protected void onProgramSet(int program) {
        int programIndex = this.getProgramIndex();
        if (programIndex >= this.programValues.length) {
            float[][] valuesOld = this.programValues;
            float[][] valuesNew = new float[programIndex + 10][];
            System.arraycopy(valuesOld, 0, valuesNew, 0, valuesOld.length);
            this.programValues = valuesNew;
        }

        if (this.programValues[programIndex] == null) {
            this.programValues[programIndex] = new float[]{-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        }
    }

    @Override
    protected void resetValue() {
        this.programValues = new float[][]{{-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE}};
    }
}
