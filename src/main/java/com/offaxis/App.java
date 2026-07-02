package com.offaxis;

import com.offaxis.asset.GltfLoader;
import com.offaxis.asset.Resources;
import com.offaxis.core.Smoothing;
import com.offaxis.core.Window;
import com.offaxis.input.HeadTracker;
import com.offaxis.input.MouseHeadTracker;
import com.offaxis.input.WebcamHeadTracker;
import com.offaxis.render.Camera;
import com.offaxis.render.Renderer;
import com.offaxis.render.ShaderProgram;
import com.offaxis.render.ShadowMap;
import com.offaxis.scene.Environment;
import com.offaxis.scene.Lighting;
import com.offaxis.scene.Model;
import com.offaxis.ui.ControlPanel;
import org.joml.Vector3f;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.lwjgl.glfw.GLFW.*;

/** Application lifecycle: owns subsystems, runs the frame loop. */
public class App {
    private static final Map<String, String> MODELS = Map.of(
            "Fortnite Plane", "models/fortnite_plane/scene.gltf",
            "Basic Plane", "models/basic_plane/scene.gltf",
            "Default", "models/default/scene.gltf",
            "Harbinger Cruiser", "models/d.s.s._harbinger_battle_cruiser/scene.gltf");
    private static final List<String> MODEL_NAMES = List.of("Fortnite Plane", "Basic Plane", "Default", "Harbinger Cruiser");

    /** Per-model appearance defaults (orientation/scale/metalness), applied on startup and model switch. */
    private static void applyModelDefaults(Params p, String name) {
        switch (name) {
            case "Fortnite Plane" -> {
                p.modelScale = 1.0f; p.modelRotX = 0f;
                p.modelRotY = -1.6f; p.modelRotZ = 0f; p.modelMetalness = 0.5f; // tune to taste
            }
            case "Basic Plane" -> {
                p.modelScale = 0.57f; p.modelRotX = (float) (Math.PI / 2.0);
                p.modelRotY = 0f; p.modelRotZ = 0f; p.modelMetalness = 0.15f; // wood toy, not metal
            }
            default -> { // Default / Harbinger Cruiser
                p.modelScale = 1.3f; p.modelRotX = 0f;
                p.modelRotY = 1.0f; p.modelRotZ = 0f; p.modelMetalness = 1.0f;
            }
        }
    }

    public void run() {
        Window window = new Window(1280, 800, "Off-Axis 3D Display");
        window.init();

        Renderer renderer = new Renderer(window.framebufferWidth(), window.framebufferHeight());
        window.onFramebufferResize(renderer::resize);

        Environment env = new Environment();
        env.init();

        ShaderProgram modelShader = new ShaderProgram(
                Resources.readString("/shaders/model.vert"),
                Resources.readString("/shaders/model.frag"));

        ShaderProgram depthShader = new ShaderProgram(
                Resources.readString("/shaders/depth.vert"),
                Resources.readString("/shaders/depth.frag"));
        ShadowMap shadowMap = new ShadowMap(2048);

        Camera camera = new Camera();
        Lighting lights = new Lighting();
        Params params = new Params();

        MouseHeadTracker mouse = new MouseHeadTracker();
        window.onScroll(mouse::addScroll);
        WebcamHeadTracker webcam = new WebcamHeadTracker();
        // Default to webcam; auto-fall back to mouse if it can't initialize.
        boolean webcamOk = webcam.start();
        final HeadTracker[] active = { webcamOk ? webcam : mouse };
        System.out.println("[HEADTRACK] webcam.start()=" + webcamOk + " -> active tracker = " + active[0].name());
        if (!webcamOk) System.out.println("Webcam tracker unavailable — using mouse.");
        // T toggles between mouse and webcam (starting/stopping the webcam as needed).
        window.onToggleTracker(() -> {
            if (active[0] == mouse) {
                if (webcam.start()) active[0] = webcam;
                else System.out.println("Webcam unavailable — staying on mouse.");
            } else {
                webcam.close();
                active[0] = mouse;
            }
        });
        // C recenters the webcam neutral (symmetric movement around wherever you sit).
        window.onRecenter(() -> { if (active[0] == webcam) webcam.recenter(); });

        ControlPanel panel = new ControlPanel(window.handle());
        applyModelDefaults(params, params.currentModel);
        Model model = GltfLoader.load(Path.of(MODELS.get(params.currentModel)));

        Vector3f head = new Vector3f(0, 0, Params.DEFAULT_HEAD_Z);
        long lastHeadLog = 0;

        while (!window.shouldClose()) {
            if (active[0] == mouse) {
                double[] cx = new double[1], cy = new double[1];
                glfwGetCursorPos(window.handle(), cx, cy);
                int[] ww = new int[1], wh = new int[1];
                glfwGetWindowSize(window.handle(), ww, wh);
                mouse.update(cx[0] / ww[0], cy[0] / wh[0]);
            }
            Vector3f tgt = active[0].getTargetHead();
            Smoothing.lerp(head, tgt, 0.1f);
            camera.updateOffAxis(head, (float) window.framebufferWidth() / window.framebufferHeight());
            long nowMs = System.currentTimeMillis();
            if (nowMs - lastHeadLog > 1000) {
                lastHeadLog = nowMs;
                System.out.printf("[HEADTRACK] loop active=%s faceDet=%s target=(%.1f,%.1f,%.1f) head=(%.1f,%.1f,%.1f)%n",
                        active[0].name(),
                        (active[0] instanceof WebcamHeadTracker w ? w.faceDetected() : "n/a"),
                        tgt.x, tgt.y, tgt.z, head.x, head.y, head.z);
            }

            lights.spotIntensity = params.lightIntensity;
            lights.ambientIntensity = params.ambientIntensity;

            if (model != null) {
                model.applyTransform(params.modelScale, params.modelRotX, params.modelRotY, params.modelRotZ,
                        params.modelZ, params.modelY + env.pedestalTopY());
                shadowMap.bindForWrite();
                model.renderDepth(depthShader, lights.lightViewProj());
            }

            renderer.beginScene();
            env.renderWalls(camera);
            env.render(camera);
            if (model != null) {
                model.render(modelShader, camera, lights, shadowMap, params.modelMetalness);
            }
            renderer.endSceneToScreen(window.framebufferWidth(), window.framebufferHeight());

            boolean faceDet = active[0] instanceof WebcamHeadTracker w && w.faceDetected();
            if (panel.render(params, MODEL_NAMES, active[0].name(), faceDet)) {
                applyModelDefaults(params, params.currentModel);
                if (model != null) model.destroy();
                model = GltfLoader.load(Path.of(MODELS.get(params.currentModel)));
            }

            window.swapBuffers();
            window.pollEvents();
        }

        if (model != null) model.destroy();
        panel.destroy();
        modelShader.destroy();
        shadowMap.destroy();
        depthShader.destroy();
        env.destroy();
        renderer.destroy();
        webcam.close();
        window.destroy();
    }
}
