package com.offaxis.asset;

import de.javagl.jgltf.model.AccessorModel;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** Shared readers for jgltf accessor data (little-endian, packed element buffers). */
public final class GltfAccessors {
    private GltfAccessors() {}

    public static FloatBuffer floats(AccessorModel acc) {
        return acc.getAccessorData().createByteBuffer().order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer();
    }

    public static int[] readIndices(AccessorModel acc, int vtxCount) {
        if (acc == null) { int[] seq = new int[vtxCount]; for (int i = 0; i < vtxCount; i++) seq[i] = i; return seq; }
        ByteBuffer bb = acc.getAccessorData().createByteBuffer().order(ByteOrder.LITTLE_ENDIAN);
        int comp = acc.getComponentType();
        int n = acc.getCount();
        int[] out = new int[n];
        if (comp == 5125) { IntBuffer ib = bb.asIntBuffer(); for (int i = 0; i < n; i++) out[i] = ib.get(i); }
        else if (comp == 5123) { var sb = bb.asShortBuffer(); for (int i = 0; i < n; i++) out[i] = sb.get(i) & 0xFFFF; }
        else { for (int i = 0; i < n; i++) out[i] = bb.get(i) & 0xFF; }
        return out;
    }

    /** Read a VEC4 accessor into 4 floats/element, decoding integer component types (for JOINTS_0/WEIGHTS_0). */
    public static float[] readVec4(AccessorModel acc) {
        ByteBuffer bb = acc.getAccessorData().createByteBuffer().order(ByteOrder.LITTLE_ENDIAN);
        int comp = acc.getComponentType();
        int n = acc.getCount() * 4;
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            switch (comp) {
                case 5126 -> out[i] = bb.getFloat(i * 4);          // FLOAT
                case 5125 -> out[i] = bb.getInt(i * 4);            // UNSIGNED_INT
                case 5123 -> out[i] = bb.getShort(i * 2) & 0xFFFF; // UNSIGNED_SHORT
                default   -> out[i] = bb.get(i) & 0xFF;            // UNSIGNED_BYTE
            }
        }
        return out;
    }
}
