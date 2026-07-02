package com.offaxis.ui;

import com.offaxis.Params;
import imgui.ImGui;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import imgui.type.ImFloat;
import imgui.type.ImInt;

/** Dear ImGui control panel: swarm tuning + lighting + tracker status. */
public class ControlPanel {
    private final ImGuiImplGlfw glfw = new ImGuiImplGlfw();
    private final ImGuiImplGl3 gl3 = new ImGuiImplGl3();

    private final ImInt count = new ImInt();
    private final ImFloat scale = new ImFloat();
    private final ImFloat speedMin = new ImFloat();
    private final ImFloat speedMax = new ImFloat();
    private final ImFloat yaw = new ImFloat();
    private final ImFloat pitch = new ImFloat();
    private final ImFloat metalness = new ImFloat();
    private final ImFloat headSens = new ImFloat();
    private final ImFloat spot = new ImFloat();
    private final ImFloat ambient = new ImFloat();

    public ControlPanel(long windowHandle) {
        ImGui.createContext();
        glfw.init(windowHandle, true);
        gl3.init("#version 330 core");
    }

    public void render(Params p, String trackerName, boolean faceDetected) {
        count.set(p.planeCount); scale.set(p.planeScale);
        speedMin.set(p.speedMin); speedMax.set(p.speedMax);
        yaw.set(p.flightYaw); pitch.set(p.flightPitch);
        metalness.set(p.planeMetalness); headSens.set(p.headSensitivity);
        spot.set(p.lightIntensity); ambient.set(p.ambientIntensity);

        // gl3.newFrame() lazily builds the font-atlas texture on the first frame; without it
        // ImGui.newFrame() asserts "Font Atlas not built".
        gl3.newFrame();
        glfw.newFrame();
        ImGui.newFrame();

        ImGui.begin("Controls");
        if (ImGui.collapsingHeader("Swarm")) {
            if (ImGui.sliderInt("Count", count.getData(), 1, 20)) p.planeCount = count.get();
            if (ImGui.sliderFloat("Scale", scale.getData(), 0.05f, 1.0f)) p.planeScale = scale.get();
            if (ImGui.sliderFloat("Speed Min", speedMin.getData(), 5f, 80f)) p.speedMin = speedMin.get();
            if (ImGui.sliderFloat("Speed Max", speedMax.getData(), 5f, 120f)) p.speedMax = speedMax.get();
            if (ImGui.sliderFloat("Yaw", yaw.getData(), (float) -Math.PI, (float) Math.PI)) p.flightYaw = yaw.get();
            if (ImGui.sliderFloat("Pitch", pitch.getData(), (float) -Math.PI, (float) Math.PI)) p.flightPitch = pitch.get();
            if (ImGui.sliderFloat("Metalness", metalness.getData(), 0f, 1f)) p.planeMetalness = metalness.get();
        }
        if (ImGui.collapsingHeader("Lighting")) {
            if (ImGui.sliderFloat("Spot Intensity", spot.getData(), 0f, 10000f)) p.lightIntensity = spot.get();
            if (ImGui.sliderFloat("Ambient", ambient.getData(), 0f, 10f)) p.ambientIntensity = ambient.get();
        }
        if (ImGui.collapsingHeader("Tracking")) {
            if (ImGui.sliderFloat("Head Sensitivity", headSens.getData(), 0.2f, 3.0f)) p.headSensitivity = headSens.get();
        }
        ImGui.separator();
        ImGui.text("Tracker: " + trackerName + "   Face: " + (faceDetected ? "yes" : "no"));
        ImGui.end();

        ImGui.render();
        gl3.renderDrawData(ImGui.getDrawData());
    }

    public void destroy() {
        gl3.shutdown();
        glfw.shutdown();
        ImGui.destroyContext();
    }
}
