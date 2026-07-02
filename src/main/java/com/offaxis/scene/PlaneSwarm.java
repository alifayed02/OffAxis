package com.offaxis.scene;

import com.offaxis.Params;
import com.offaxis.render.Camera;
import com.offaxis.render.ShaderProgram;
import com.offaxis.render.ShadowMap;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Endless stream of skinned planes flying from the back wall (SPAWN_Z) toward the viewer.
 *  Motion is a pure static function (advance/respawn); rendering draws the shared SkinnedModel N times. */
public class PlaneSwarm {
    public static final float SPAWN_Z = -80f;
    public static final float DESPAWN_Z = 30f;
    public static final float X_RANGE = 11f;
    public static final float Y_RANGE = 7f;

    private final SkinnedModel model;
    private final Params params;
    private final Random rng;
    private final List<PlaneInstance> planes = new ArrayList<>();

    public PlaneSwarm(SkinnedModel model, Params params, long seed) {
        this.model = model;
        this.params = params;
        this.rng = new Random(seed);
        resize(params.planeCount);
    }

    public List<PlaneInstance> planes() { return planes; }

    private void resize(int n) {
        while (planes.size() < n) {
            PlaneInstance p = new PlaneInstance();
            respawn(p, params, rng, true);
            p.palette = new Matrix4f[model.jointCount()];
            for (int i = 0; i < p.palette.length; i++) p.palette[i] = new Matrix4f();
            planes.add(p);
        }
        while (planes.size() > n) planes.remove(planes.size() - 1);
    }

    public void update(float dt, float time) {
        if (planes.size() != Math.max(0, params.planeCount)) resize(Math.max(0, params.planeCount));
        for (PlaneInstance p : planes) {
            advance(p, dt, params, rng);
            model.skeleton().computePalette(time + p.phase, p.palette);
        }
    }

    public void render(ShaderProgram shader, Camera cam, Lighting lights, ShadowMap shadowMap, float metalness) {
        for (PlaneInstance p : planes)
            model.renderInstance(shader, cam, lights, shadowMap, p.model, p.palette, metalness);
    }

    public void renderDepth(ShaderProgram depthShader, Matrix4f lightViewProj) {
        for (PlaneInstance p : planes)
            model.renderDepthInstance(depthShader, lightViewProj, p.model, p.palette);
    }

    /** Advance z toward the viewer; respawn at the back wall once past DESPAWN_Z; rebuild the model matrix. */
    public static void advance(PlaneInstance p, float dt, Params params, Random rng) {
        p.z += p.speed * dt;
        if (p.z > DESPAWN_Z) respawn(p, params, rng, false);
        p.model.identity()
                .translate(p.x, p.y, p.z)
                .rotateY(params.flightYaw)
                .rotateX(params.flightPitch)
                .scale(params.planeScale);
    }

    /** Randomize position/speed/phase. spread=true seeds z across [SPAWN_Z, 0] for initial population. */
    public static void respawn(PlaneInstance p, Params params, Random rng, boolean spread) {
        p.x = (rng.nextFloat() * 2f - 1f) * X_RANGE;
        p.y = (rng.nextFloat() * 2f - 1f) * Y_RANGE;
        p.speed = params.speedMin + rng.nextFloat() * (params.speedMax - params.speedMin);
        p.phase = rng.nextFloat() * 100f;
        p.z = spread ? SPAWN_Z + rng.nextFloat() * (-SPAWN_Z) : SPAWN_Z;
    }
}
