package com.offaxis.scene;

import com.offaxis.Params;
import com.offaxis.asset.Resources;
import com.offaxis.render.Camera;
import com.offaxis.render.Mesh;
import com.offaxis.render.ShaderProgram;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL14.glBlendEquation;
import static org.lwjgl.opengl.GL14.GL_FUNC_ADD;

/** Deep virtual chamber: variable-density grid (additive shader) + wall dimensions. */
public class Environment {
    private static final int NUM_Z_LINES = 20;
    private static final float STEP_X = 2.0f;

    private Mesh gridMesh;
    private ShaderProgram gridShader;

    private com.offaxis.render.Mesh wallMesh;
    private com.offaxis.render.ShaderProgram wallShader;
    private final org.joml.Matrix4f wallModel = new org.joml.Matrix4f();

    /** Pure geometry generation — mirrors the source createEnvironment(). Testable without GL. */
    public static float[] buildGridVertices() {
        float w = Params.SCREEN_WIDTH_CM, h = Params.SCREEN_HEIGHT_CM, d = Params.BOX_DEPTH_CM;
        List<Float> v = new ArrayList<>();

        // Floor & ceiling: X-axis lines running into depth.
        for (float x = -w / 2; x <= w / 2 + 1e-4f; x += STEP_X) {
            push(v, x, -h / 2, 0); push(v, x, -h / 2, -d);
            push(v, x, h / 2, 0);  push(v, x, h / 2, -d);
        }
        // Floor/ceiling horizontals with exponential Z spacing.
        for (int i = 0; i <= NUM_Z_LINES; i++) {
            float t = (float) i / NUM_Z_LINES;
            float z = (float) (-d * Math.pow(t, 1.5));
            push(v, -w / 2, -h / 2, z); push(v, w / 2, -h / 2, z);
            push(v, -w / 2, h / 2, z);  push(v, w / 2, h / 2, z);
        }
        // Walls (verticals) with exponential Z spacing.
        for (int i = 0; i <= NUM_Z_LINES; i++) {
            float t = (float) i / NUM_Z_LINES;
            float z = (float) (-d * Math.pow(t, 1.5));
            push(v, -w / 2, -h / 2, z); push(v, -w / 2, h / 2, z);
            push(v, w / 2, -h / 2, z);  push(v, w / 2, h / 2, z);
        }
        // Back wall.
        for (float x = -w / 2; x <= w / 2 + 1e-4f; x += STEP_X) { push(v, x, -h / 2, -d); push(v, x, h / 2, -d); }
        for (float y = -h / 2; y <= h / 2 + 1e-4f; y += STEP_X) { push(v, -w / 2, y, -d); push(v, w / 2, y, -d); }
        // Wall horizontals (left/right).
        for (float y = -h / 2; y <= h / 2 + 1e-4f; y += STEP_X) {
            push(v, -w / 2, y, 0); push(v, -w / 2, y, -d);
            push(v, w / 2, y, 0);  push(v, w / 2, y, -d);
        }

        float[] out = new float[v.size()];
        for (int i = 0; i < out.length; i++) out[i] = v.get(i);
        return out;
    }

    private static void push(List<Float> v, float x, float y, float z) { v.add(x); v.add(y); v.add(z); }

    /** Build GL resources. Requires an active GL context. */
    public void init() {
        gridMesh = Mesh.positions(buildGridVertices(), GL_LINES);
        gridShader = new ShaderProgram(
                Resources.readString("/shaders/grid.vert"),
                Resources.readString("/shaders/grid.frag"));

        wallMesh = buildWallBox(Params.SCREEN_WIDTH_CM, Params.SCREEN_HEIGHT_CM, Params.BOX_DEPTH_CM);
        wallShader = new com.offaxis.render.ShaderProgram(
                com.offaxis.asset.Resources.readString("/shaders/walls.vert"),
                com.offaxis.asset.Resources.readString("/shaders/walls.frag"));
        wallModel.identity().translate(0f, 0f, -Params.BOX_DEPTH_CM / 2f);
    }

    /** Unit-less outward-wound box centered at origin (caller translates). With GL_CULL_FACE culling GL_FRONT,
     *  the near wall is culled (opening the chamber toward viewer) and the interior of the five far walls remains visible. */
    private static com.offaxis.render.Mesh buildWallBox(float w, float h, float d) {
        float x = w / 2, y = h / 2, z = d / 2;
        // 8 corners
        float[] c = {
            -x,-y,-z,  x,-y,-z,  x,y,-z,  -x,y,-z, // back
            -x,-y, z,  x,-y, z,  x,y, z,  -x,y, z  // front
        };
        // 12 triangles (36 indices), outward-wound so GL_FRONT cull removes near wall and keeps chamber interior
        int[] idx = {
            0,2,1, 2,0,3,   // back
            4,5,6, 6,7,4,   // front
            4,1,5, 1,4,0,   // bottom
            3,6,2, 6,3,7,   // top
            4,3,0, 3,4,7,   // left
            1,6,5, 6,1,2    // right
        };
        return new com.offaxis.render.Mesh(c, idx, new int[]{3}, org.lwjgl.opengl.GL11.GL_TRIANGLES);
    }

    public void renderWalls(Camera cam) {
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_CULL_FACE);
        org.lwjgl.opengl.GL11.glCullFace(org.lwjgl.opengl.GL11.GL_FRONT); // show BackSide, like THREE.BackSide
        // Push wall fragments slightly deeper so the grid lines that lie ON the wall planes
        // aren't z-fought (which showed up as dashed/broken coplanar lines).
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL);
        org.lwjgl.opengl.GL11.glPolygonOffset(1.0f, 2.0f);
        wallShader.use();
        wallShader.setMat4("uViewProjection", cam.viewProjection());
        wallShader.setMat4("uModel", wallModel);
        wallMesh.draw();
        org.lwjgl.opengl.GL11.glPolygonOffset(0.0f, 0.0f);
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL);
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_CULL_FACE);
    }

    public void render(Camera cam) {
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE); // additive
        glBlendEquation(GL_FUNC_ADD);
        glDepthMask(false); // depthWrite: false
        glDepthFunc(GL_LEQUAL); // allow coplanar grid to pass over walls

        gridShader.use();
        gridShader.setMat4("uViewProjection", cam.viewProjection());
        gridShader.setVec3("uColor", 0.247f, 0.600f, 0.255f); // #3F9941
        gridMesh.draw();

        glDepthMask(true);
        glDepthFunc(GL_LESS); // restore default depth comparison
        glDisable(GL_BLEND);
    }

    public float pedestalTopY() { return -Params.SCREEN_HEIGHT_CM / 2f; }
    public float pedestalZ() { return -Params.BOX_DEPTH_CM / 2f; }

    public void destroy() {
        if (gridMesh != null) gridMesh.destroy();
        if (gridShader != null) gridShader.destroy();
        if (wallMesh != null) wallMesh.destroy();
        if (wallShader != null) wallShader.destroy();
    }
}
