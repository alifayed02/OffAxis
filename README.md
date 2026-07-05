# Off-Axis

> a screen that behaves like a real window into a deep virtual room

A native Java 25 + LWJGL 3 rendering demo that turns an ordinary monitor into a
window onto a virtual chamber. A webcam tracks your head in real space and the
scene re-projects every frame so that looking left, right, or leaning in reveals
the sides and depth of the room the way a physical window would, giving motion
parallax with no glasses and no stereo.

The parallax is not a texture trick or a tilt-shift on a flat image. The camera
builds a genuinely *asymmetric* view frustum whose apex sits at your tracked
eye position and whose base is pinned to the plane of the screen, so the pixels
on the glass stay fixed to the real world while everything behind them shifts
correctly with your viewpoint. Inside the chamber: a variable-density cyberpunk
grid, physically-based metallic-roughness models under a spotlight, and an
endless swarm of skinned planes flying out of the depth toward you.

## Build

The project is built with [Elide](https://elide.dev), a single-binary build
system and runtime that replaces the Gradle stack here: there is no
`build.gradle`, no `gradle/` directory, and no daemon; the whole manifest is a
few lines of [`elide.pkl`](./elide.pkl).

    elide install            # resolve deps (LWJGL + OpenCV + ImGui native-classifier jars)
    tools/setup-natives.sh   # extract the LWJGL/OpenCV dylibs into ./natives
    elide run                # launch the demo
    elide test               # run the JUnit 5 unit tests

Targets macOS on Apple Silicon (native classifier `natives-macos-arm64` /
`macosx-arm64`); for other platforms, swap the classifier dependencies in
`elide.pkl` and re-run the natives setup. Webcam tracking is on by default;
macOS will prompt for camera permission on first use.

## Structure

- [`elide.pkl`](./elide.pkl): Project manifest; replaces `build.gradle`
- [`src/main/java`](./src/main/java): All application logic (`com.offaxis.*`)
- [`src/main/resources/shaders`](./src/main/resources/shaders): GLSL for the grid, walls, PBR model, shadow depth, and tone-map passes
- [`models/`](./models): glTF models and the YuNet face-detection ONNX

### Java Packages

- [`core`](./src/main/java/com/offaxis/core): `Window` (GLFW + GL 3.3 core), `Time`, `Smoothing`
- [`input`](./src/main/java/com/offaxis/input): head tracking: `HeadTracker` interface, `HeadMapping` (face-to-head math), `WebcamHeadTracker` + `FaceTracker` (OpenCV/YuNet + solvePnP, default), `OneEuroFilter` smoothing, and `MouseHeadTracker` fallback
- [`render`](./src/main/java/com/offaxis/render): `Camera` (the off-axis frustum), `Renderer` (offscreen FBO + ACES), `ShadowMap` (spotlight depth + 3x3 PCF), and GL wrappers `ShaderProgram`, `Mesh`, `Texture`, `Framebuffer`
- [`scene`](./src/main/java/com/offaxis/scene): `Environment` (grid + chamber walls + procedural IBL), `Lighting`, `Material` (Cook-Torrance PBR), static `Model`, and the flying swarm: `SkinnedModel`, `Skeleton`, `AnimationChannel`, `PlaneInstance`, `PlaneSwarm`
- [`asset`](./src/main/java/com/offaxis/asset): glTF loading (`GltfLoader`, `SkinnedGltfLoader`, shared `GltfAccessors` + `MaterialFactory`) and classpath/file `Resources`
- [`ui`](./src/main/java/com/offaxis/ui): `ControlPanel` (Dear ImGui)

### Shaders

- [`grid`](./src/main/resources/shaders): the depth-faded wireframe chamber grid
- [`walls`](./src/main/resources/shaders): the dark room enclosing the grid (outward-wound box)
- [`model`](./src/main/resources/shaders): metallic-roughness Cook-Torrance PBR with normal maps, spotlight PCF self-shadowing, and ambient specular from the procedural environment; `model_skinned` adds the joint-palette skinning path
- [`depth`](./src/main/resources/shaders): light-space depth for the shadow map (`depth_skinned` for the swarm)
- [`tonemap`](./src/main/resources/shaders): ACES filmic tone-mapping resolve of the HDR framebuffer

## How it works

The projection follows the generalized-perspective / off-axis model (Kooima,
after Johnny Lee's Wii head-tracking demo): given the eye position relative to
the screen plane, [`Camera`](./src/main/java/com/offaxis/render/Camera.java)
constructs a frustum with `left/right/bottom/top` offset by the head's `x`/`y`
and scaled by `near/z`, then places the view at the head looking down `-Z`. The
screen is the projection plane, so world geometry at `z = 0` never moves while
everything behind it responds to your head, producing the illusion of depth
through a window.

The head position is metric, not guessed from face size.
[`FaceTracker`](./src/main/java/com/offaxis/input/FaceTracker.java) runs YuNet
on the webcam feed to get five facial landmarks, then solves PnP against a
canonical 3D face model and the camera intrinsics. That yields a stable
translation in centimetres, far steadier than inferring depth from inter-eye
distance, which a One-Euro filter smooths before it drives the frustum. If the
camera is unavailable or permission is denied, tracking falls back to the mouse
automatically (toggle with **T**).

The chamber is lit with full metallic-roughness PBR: a spotlight casts PCF
self-shadows from a depth map, and metals reflect a procedurally-generated
environment rather than rendering black. Everything is drawn into an HDR
offscreen buffer and resolved with ACES tone mapping.

### Controls

- **Head / mouse**: drives the off-axis parallax; **scroll** sets head depth (Z)
- **T**: toggle tracking (webcam / mouse) · **F**: fullscreen · **Esc**: quit
- **Control panel**: model select, transform, swarm tuning, and spot/ambient lighting

## Credits

Ported from the Three.js/WebGL `off-axis-demo`. Off-axis projection follows
Robert Kooima's *Generalized Perspective Projection* and the head-coupled
parallax popularized by Johnny Chung Lee's Wii Remote head-tracking demo. Face
detection uses [YuNet](https://github.com/opencv/opencv_zoo) via OpenCV. glTF
model licenses are in each model's directory under [`models/`](./models).
