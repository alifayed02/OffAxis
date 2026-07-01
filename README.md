# Off-Axis 3D Display (Java + OpenGL)

A native Java 25 + LWJGL 3 port of the off-axis-projection "window into a virtual
world" demo. A pluggable head tracker drives a per-frame asymmetric projection so
the screen behaves like a window into a deep virtual chamber (variable-density
cyberpunk grid + a textured, lit 3D model), with metallic-roughness Cook-Torrance
PBR (normal maps + ambient specular), spotlight self-shadowing, ACES tone mapping,
and a Dear ImGui control panel.

## Requirements
- [Elide](https://elide.dev) 1.3.x (`elide` on your `PATH`) — builds/runs/tests via `elide.pkl`
- JDK 25 (Elide manages the toolchain; JDK 25 must be resolvable)
- macOS on Apple Silicon (native classifier `natives-macos-arm64`; adjust the
  `natives-macos-arm64` deps in `elide.pkl` and re-run the natives setup for other platforms)

## Setup
    elide install            # resolve dependencies (incl. LWJGL + OpenCV native classifier jars)
    tools/setup-natives.sh   # extract LWJGL and OpenCV dylibs into ./natives (see elide.pkl jvm.flags)

**Webcam head tracking:** Enabled by default. On first use, macOS will prompt for camera permission—grant it to your terminal app. If the camera is unavailable or permission is denied, the tracker automatically falls back to mouse control. The YuNet face detection model is loaded from `models/face_detection_yunet.onnx`.

## Run
    elide run

## Controls
- **Mouse:** moves the tracked "head" → off-axis parallax (active when tracker falls back to mouse)
- **Scroll:** head depth (Z), clamped 15–120 cm
- **T:** toggle head tracking (webcam ⇄ mouse)
- **F:** toggle fullscreen
- **Esc:** quit
- **Controls panel:** model select (Default / Harbinger Cruiser), scale/rotation/position, spot & ambient light

## Architecture
- `core/` — `Window` (GLFW + GL 3.3 core), `Time`, `Smoothing`
- `input/` — `HeadTracker` interface, `HeadMapping` (shared face→head math), `MouseHeadTracker`, and `WebcamHeadTracker` + `FaceTracker` (OpenCV/YuNet, default; falls back to mouse if the camera is unavailable)
- `render/` — `Camera` (off-axis frustum), `Renderer` (FBO + ACES), `ShaderProgram`, `Mesh`, `Texture`, `Framebuffer`, `ShadowMap` (spotlight depth map, 3×3 PCF)
- `scene/` — `Environment` (grid + walls), `Lighting`, `Model`, `Material` (PBR material; `model.frag` is Cook-Torrance metallic-roughness)
- `asset/` — `GltfLoader`, `Resources`
- `ui/` — `ControlPanel` (Dear ImGui)

## Deferred / future work
- Skeletal/keyframe glTF animation
- Image-based lighting (prefiltered environment map)

## Build & Tests
    elide build   # compile
    elide test    # run the JUnit 5 unit tests
