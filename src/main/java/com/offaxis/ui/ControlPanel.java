package com.offaxis.ui;

import com.offaxis.Params;
import imgui.ImGui;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import imgui.type.ImFloat;
import imgui.type.ImInt;

import java.util.List;

/** Dear ImGui control panel mirroring the source dat.GUI folders. */
public class ControlPanel {
    private final ImGuiImplGlfw glfw = new ImGuiImplGlfw();
    private final ImGuiImplGl3 gl3 = new ImGuiImplGl3();

    private final ImFloat scale = new ImFloat();
    private final ImFloat rotX = new ImFloat();
    private final ImFloat rotY = new ImFloat();
    private final ImFloat rotZ = new ImFloat();
    private final ImFloat posZ = new ImFloat();
    private final ImFloat posY = new ImFloat();
    private final ImFloat metalness = new ImFloat();
    private final ImFloat spot = new ImFloat();
    private final ImFloat ambient = new ImFloat();
    private final ImInt modelIdx = new ImInt();

    public ControlPanel(long windowHandle) {
        ImGui.createContext();
        glfw.init(windowHandle, true);
        gl3.init("#version 330 core");
    }

    /** Returns true if the selected model changed this frame. */
    public boolean render(Params p, List<String> modelNames, String trackerName, boolean faceDetected) {
        // sync widget state from params
        scale.set(p.modelScale); rotX.set(p.modelRotX); rotY.set(p.modelRotY); rotZ.set(p.modelRotZ);
        posZ.set(p.modelZ); posY.set(p.modelY); metalness.set(p.modelMetalness);
        spot.set(p.lightIntensity); ambient.set(p.ambientIntensity);
        int currentIdx = Math.max(0, modelNames.indexOf(p.currentModel));
        modelIdx.set(currentIdx);

        // gl3.newFrame() lazily builds the font-atlas texture (via createDeviceObjects)
        // on the first frame; without it, ImGui.newFrame() asserts "Font Atlas not built".
        gl3.newFrame();
        glfw.newFrame();
        ImGui.newFrame();

        boolean modelChanged = false;
        ImGui.begin("Controls");
        if (ImGui.collapsingHeader("Model Settings")) {
            String[] names = modelNames.toArray(new String[0]);
            if (ImGui.combo("Select Model", modelIdx, names)) {
                p.currentModel = names[modelIdx.get()];
                modelChanged = true;
            }
            if (ImGui.sliderFloat("Scale", scale.getData(), 0.1f, 5.0f)) p.modelScale = scale.get();
            if (ImGui.sliderFloat("Rotation X", rotX.getData(), (float) -Math.PI, (float) Math.PI)) p.modelRotX = rotX.get();
            if (ImGui.sliderFloat("Rotation Y", rotY.getData(), (float) -Math.PI, (float) Math.PI)) p.modelRotY = rotY.get();
            if (ImGui.sliderFloat("Rotation Z", rotZ.getData(), (float) -Math.PI, (float) Math.PI)) p.modelRotZ = rotZ.get();
            if (ImGui.sliderFloat("Position Z", posZ.getData(), -50f, 5f)) p.modelZ = posZ.get();
            if (ImGui.sliderFloat("Position Y", posY.getData(), -20f, 20f)) p.modelY = posY.get();
            if (ImGui.sliderFloat("Metalness", metalness.getData(), 0f, 1f)) p.modelMetalness = metalness.get();
        }
        if (ImGui.collapsingHeader("Lighting")) {
            if (ImGui.sliderFloat("Spot Intensity", spot.getData(), 0f, 10000f)) p.lightIntensity = spot.get();
            if (ImGui.sliderFloat("Ambient", ambient.getData(), 0f, 10f)) p.ambientIntensity = ambient.get();
        }
        ImGui.separator();
        ImGui.text("Tracker: " + trackerName + "   Face: " + (faceDetected ? "yes" : "no"));
        ImGui.end();

        ImGui.render();
        gl3.renderDrawData(ImGui.getDrawData());
        return modelChanged;
    }

    public void destroy() {
        gl3.shutdown();
        glfw.shutdown();
        ImGui.destroyContext();
    }
}
