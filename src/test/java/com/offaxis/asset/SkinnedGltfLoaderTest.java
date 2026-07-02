package com.offaxis.asset;

import com.offaxis.scene.Skeleton;
import org.joml.Matrix4f;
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
    void paletteIsIdentityAtBindPose() {
        SkinnedGltfLoader.SkinnedMeshData d = SkinnedGltfLoader.loadData(PLANE);
        assertNotNull(d);
        Skeleton s = d.skeleton;
        Matrix4f[] out = new Matrix4f[s.jointCount()];
        for (int i = 0; i < out.length; i++) out[i] = new Matrix4f();
        s.computePalette(0f, out); // t=0: animated joints equal their bind rotation
        for (int j = 0; j < out.length; j++)
            assertTrue(out[j].equals(new Matrix4f(), 1e-3f), "palette[" + j + "] ~= identity at bind pose");
    }
}
