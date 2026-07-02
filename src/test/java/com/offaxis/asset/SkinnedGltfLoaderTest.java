package com.offaxis.asset;

import com.offaxis.scene.Skeleton;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SkinnedGltfLoaderTest {
    private static final Path PLANE = Path.of("models/basic_plane/scene.gltf");

    @Test
    void loadsSixJointSkeleton() {
        SkinnedGltfLoader.SkinnedMeshData d = SkinnedGltfLoader.loadData(PLANE);
        assertNotNull(d, "basic_plane should load");
        assertEquals(6, d.skeleton.jointCount());
        assertEquals(3.333f, d.skeleton.duration(), 0.05f);
    }

    @Test
    void geometryHasSkinningAttributes() {
        SkinnedGltfLoader.SkinnedMeshData d = SkinnedGltfLoader.loadData(PLANE);
        assertNotNull(d);
        assertFalse(d.prims.isEmpty());
        for (SkinnedGltfLoader.PrimGeo g : d.prims) {
            assertEquals(0, g.interleaved().length % 20, "20 floats per vertex");
            int verts = g.interleaved().length / 20;
            for (int v = 0; v < verts; v++) {
                for (int k = 0; k < 4; k++) {
                    float ji = g.interleaved()[v * 20 + 12 + k]; // joints block at offset 12
                    assertTrue(ji >= 0f && ji <= 5f, "joint index in [0,5], was " + ji);
                }
            }
        }
    }

    @Test
    void bindPoseFitsAndCentersAfterNormalize() {
        SkinnedGltfLoader.SkinnedMeshData d = SkinnedGltfLoader.loadData(PLANE);
        assertNotNull(d);
        Skeleton s = d.skeleton;
        Matrix4f[] palette = new Matrix4f[s.jointCount()];
        for (int i = 0; i < palette.length; i++) palette[i] = new Matrix4f();
        s.computePalette(0f, palette);

        // Skin every vertex at bind pose, then apply the normalize transform the loader produced.
        float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        Vector3f acc = new Vector3f(), tmp = new Vector3f();
        for (SkinnedGltfLoader.PrimGeo g : d.prims) {
            float[] v = g.interleaved();
            for (int o = 0; o + 19 < v.length; o += 20) {
                acc.set(0, 0, 0);
                for (int k = 0; k < 4; k++) {
                    float w = v[o + 16 + k];
                    if (w == 0f) continue;
                    int j = (int) v[o + 12 + k];
                    tmp.set(v[o], v[o + 1], v[o + 2]);
                    palette[j].transformPosition(tmp);
                    acc.add(tmp.mul(w));
                }
                d.normalize.transformPosition(acc); // acc mutated
                min[0]=Math.min(min[0],acc.x); max[0]=Math.max(max[0],acc.x);
                min[1]=Math.min(min[1],acc.y); max[1]=Math.max(max[1],acc.y);
                min[2]=Math.min(min[2],acc.z); max[2]=Math.max(max[2],acc.z);
            }
        }
        float span = Math.max(max[0]-min[0], Math.max(max[1]-min[1], max[2]-min[2]));
        assertEquals(22f, span, 0.5f, "largest dimension fit to ~22 units");
        assertEquals(0f, (min[0]+max[0])/2f, 0.5f, "centered X");
        assertEquals(0f, (min[1]+max[1])/2f, 0.5f, "centered Y");
        assertEquals(0f, (min[2]+max[2])/2f, 0.5f, "centered Z");
    }
}
