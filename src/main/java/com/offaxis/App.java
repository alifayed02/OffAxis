package com.offaxis;

import com.offaxis.asset.Resources;
import com.offaxis.asset.SkinnedGltfLoader;
import com.offaxis.core.Smoothing;
import com.offaxis.core.Window;
import com.offaxis.input.HeadMapping;
import com.offaxis.input.HeadTracker;
import com.offaxis.input.MouseHeadTracker;
import com.offaxis.input.WebcamHeadTracker;
import com.offaxis.render.Camera;
import com.offaxis.render.Renderer;
import com.offaxis.render.ShaderProgram;
import com.offaxis.render.ShadowMap;
import com.offaxis.scene.Environment;
import com.offaxis.scene.Lighting;
import com.offaxis.scene.PlaneSwarm;
import com.offaxis.scene.SkinnedModel;
import com.offaxis.ui.ControlPanel;
import org.joml.Vector3f;

import java.nio.file.Path;

import static org.lwjgl.glfw.GLFW.*;

/** Application lifecycle: owns subsystems, runs the frame loop (flying plane swarm). */
public class App {
    public void run() {
        Window window = new Window(1280, 800, "Off-Axis 3D Display");
        window.init();

        Renderer renderer = new Renderer(window.framebufferWidth(), window.framebufferHeight());
        window.onFramebufferResize(renderer::resize);

        Environment env = new Environment();
        env.init();

        ShaderProgram modelSkinnedShader = new ShaderProgram(
                Resources.readString("/shaders/model_skinned.vert"),
                Resources.readString("/shaders/model.frag"));
        ShaderProgram depthSkinnedShader = new ShaderProgram(
                Resources.readString("/shaders/depth_skinned.vert"),
                Resources.readString("/shaders/depth.frag"));
        ShadowMap shadowMap = new ShadowMap(2048);

        Camera camera = new Camera();
        Lighting lights = new Lighting();
        Params params = new Params();

        MouseHeadTracker mouse = new MouseHeadTracker();
        window.onScroll(mouse::addScroll);
        WebcamHeadTracker webcam = new WebcamHeadTracker();
        boolean webcamOk = webcam.start();
        final HeadTracker[] active = { webcamOk ? webcam : mouse };
        if (!webcamOk) System.out.println("Webcam tracker unavailable — using mouse.");
        window.onToggleTracker(() -> {
            if (active[0] == mouse) {
                if (webcam.start()) active[0] = webcam;
                else System.out.println("Webcam unavailable — staying on mouse.");
            } else {
                webcam.close();
                active[0] = mouse;
            }
        });
        window.onRecenter(() -> { if (active[0] == webcam) webcam.recenter(); });

        ControlPanel panel = new ControlPanel(window.handle());

        SkinnedModel plane = SkinnedGltfLoader.upload(
                SkinnedGltfLoader.loadData(Path.of("models/basic_plane/scene.gltf")));
        PlaneSwarm swarm = plane != null ? new PlaneSwarm(plane, params, 1234L) : null;
        if (swarm == null) System.err.println("Plane model failed to load — swarm disabled.");

        Vector3f head = new Vector3f(0, 0, Params.DEFAULT_HEAD_Z);
        long prevNanos = System.nanoTime();
        float time = 0f;

        while (!window.shouldClose()) {
            long now = System.nanoTime();
            float dt = (now - prevNanos) / 1_000_000_000f;
            prevNanos = now;
            if (dt > 0.1f) dt = 0.1f; // clamp after a stall so planes don't teleport
            time += dt;

            if (active[0] == mouse) {
                double[] cx = new double[1], cy = new double[1];
                glfwGetCursorPos(window.handle(), cx, cy);
                int[] ww = new int[1], wh = new int[1];
                glfwGetWindowSize(window.handle(), ww, wh);
                mouse.update(cx[0] / ww[0], cy[0] / wh[0]);
            }
            Smoothing.lerp(head, active[0].getTargetHead(), 0.1f);
            camera.updateOffAxis(head, (float) window.framebufferWidth() / window.framebufferHeight());

            lights.spotIntensity = params.lightIntensity;
            lights.ambientIntensity = params.ambientIntensity;
            HeadMapping.sensitivity = params.headSensitivity;

            if (swarm != null) {
                swarm.update(dt, time, head.z);
                shadowMap.bindForWrite();
                swarm.renderDepth(depthSkinnedShader, lights.lightViewProj());
            }

            renderer.beginScene();
            env.renderWalls(camera);
            env.render(camera);
            if (swarm != null) swarm.render(modelSkinnedShader, camera, lights, shadowMap, params.planeMetalness);
            renderer.endSceneToScreen(window.framebufferWidth(), window.framebufferHeight());

            boolean faceDet = active[0] instanceof WebcamHeadTracker w && w.faceDetected();
            panel.render(params, active[0].name(), faceDet);

            window.swapBuffers();
            window.pollEvents();
        }

        if (plane != null) plane.destroy();
        panel.destroy();
        modelSkinnedShader.destroy();
        shadowMap.destroy();
        depthSkinnedShader.destroy();
        env.destroy();
        renderer.destroy();
        webcam.close();
        window.destroy();
    }
}
