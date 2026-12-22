# Photon form renderer

`PhotonFormRenderer` adapts the stable `PhotonForm` Values to live Photon FX. It extends CML 3.0's `FormRenderer<PhotonForm>` and implements `ITickable`.

See [version adapters](../multiversion.md) for the selected NativeBbsAccess and NativePostPreview implementations. Shared playback, parameters and form transforms remain here.

## Responsibilities

| Component | Responsibility |
| --- | --- |
| `PhotonFormRenderer` | Effect-ID changes, one-shot completion, pause/seek coordination, dummy host and cleanup |
| `PhotonFxBridge` / `IPhotonFxHandle` | Photon 2.2.8 load/start/pause/stop/retire, effect discovery and root updates |
| `PausableEntityEffectExecutor` | Runtime-rate pause, root timeline guards, authored-delay preservation and paused-host cleanup |
| `BbsFilmPauseProbe` | Read the active dashboard's public film-panel state |
| `BbsRenderBridge` | Intermediary/Mojang access and transformed-stack placement |
| `BBSPhotonClient` | Tick callbacks and cleanup on world/process exit |
| `PhotonRuntimeController` | Optional film clock, bounded seek, seed, signal history and control ownership |
| `PhotonRuntimeParameters` / `PhotonObjectCatalog` | Typed per-object overrides and runtime metadata discovery |
| `PhotonObjectAnchors` | CML attachment resolution and scoped per-object transforms |
| `PhotonPostEffects` | World requests and cropped preview post-processing with private target cleanup |

The renderer is approximately 510 lines following the CML migration. Reflection into private film fields and Minecraft signature access are no longer scattered through it. `activeRenderers` remains legacy mutable global state; no additional global registry was introduced.

## Render and timeline behavior

Picking-only passes do not start, reposition or keep FX alive. F7 exterior preview passes are ignored while the world/model-block pass owns playback. Toggling F7 restarts once to discard old world-space trails.

`ensurePlayback` reads explicit CML `previewTick` / `animationTick` values when available and falls back to entity age. Backward seeking resets one-shot completion and restarts the effect. Pause still combines the saved `paused` Value, film-panel state, timeline movement and the existing seek window. This migration does not introduce deterministic resimulation to arbitrary timeline positions.

The inherited CML renderer already applies form, overlay and bodypart transforms. The bridge uses that stack once instead of appending the form transform again. The palette thumbnail uses `bbs_photon:textures/photon_texture.png`.

The place of the effect in the world comes from `NativeBbsAccess.fromCamera`. On 1.21.1 the hosts draw a film at the solid terrain layer when a shader pack is on, with the view of the camera in the stack and an identity model view; a model block, and a film without a pack, have it the other way round. The view of the pass (`BBSRendering.camera`) is taken out of model view times stack, which gives the same place in both cases. `Camera.rotation()` is not enough: Iris also puts the roll and the bobbing in the view. On 26.1 the host keeps the view out of the stack, so the stack is used as it is. Shadow passes (`HostRenderAccess.shadowPass`) neither place nor drive the effect, as their stack looks from the light.

Pause uses Photon's public `FXRuntime.setRate(0F)` so descendants, including 2.2.8 lights and fog, inherit zero simulation speed. The executor wraps the root tick/frame callbacks to prevent authored root-speed tracks from overriding the pause or advancing interpolated timeline animation. Resume restores the previous runtime rate and root speed. Shader expressions using world or wall-clock time remain outside this simulation pause.

Object start delays are snapshotted on pause and restored at the end of each client tick because Photon decrements them independently of simulation rate. Live playback keeps authored delays; rendering no longer forces every delay to zero. The end-tick hook also checks host liveness while paused, since zero simulation speed skips the normal executor tick callback. No saved form fields change.

## Lifecycle and shaders

Stop destroys and retires the Photon handle before releasing the dummy entity. The 100 ms watchdog stops abandoned effects. World exit and client shutdown also stop the active set. Missing effects release their dummy host; a completed one-shot does not loop until an ID change or backward seek. Authored looping emitters retain Photon's own emission behavior.

Photon still draws through its global engine, including its Iris integration. CML's shadow-pass guards and the addon picking guard do not replace visual checks with shaders enabled/disabled. Verify world playback, model blocks, bodyparts, form editor/F7, pause/scrub and disconnect cleanup in a compatible runtime.

See [CML migration](cml3-migration.md), [addon hooks](bbs-addon-hooks.md) and [Photon compatibility](photon2-compat-plan.md).

New runtime controls, serialization, client signal API and resimulation limits are described in [Photon runtime features](photon-runtime-features.md).

## Editor scene (viewport preview)

Photon draws an effect in the world pass, behind the UI. The viewport of the film form editor is painted over an opaque background, so a world effect is never seen there (the immersive palette of the model block shows the world and keeps the world path). On CML the preview of that editor (`HostRenderAccess.editorScene`) runs the effect in `PhotonEditorScene`: a shared `DummyWorld` with its own `PhotonParticleManager`, so Photon registers the particles there and not in the game world.

- Phase 1 (done): the scene exists, the effect starts in it and the manager ticks every client tick; the temporary `BBSPhoton/scene` log reports the state.
- Phase 2 (done on 1.21.1): the preview draws the manager in the pass of the viewport (`HostRenderAccess.drawEditorScene`, once per frame). The effect root is placed in the space of the editor camera (`editorSceneTransform`: position of the camera plus the inverse of its view times the stack of the draw); the manager is drawn with a model view equal to the view rotation of the editor, the projection of the viewport and a camera that stands and looks like the editor one. On 26.1 `NativeEditorSceneRenderer.render` follows LDLib's `WorldSceneRenderer` for the particles of a scene instead (the manager there extracts into a render state and submits to a `SubmitNodeStorage`): a `SceneCamera` set to the editor camera, a `CameraRenderState`, `manager.render`, then the `FeatureRenderDispatcher` solid, translucent and translucent-particle passes, with `SceneCameraContext` set for Photon's shaders and the model view set to the view rotation. The no-cull frustum of LDLib is read by reflection. It was written against the 26.1 classes and compiled, not run.
- Phase 3 (done): the world path is only a fallback in the editor (used when the scene cannot be made). The scene stays alive between restarts (releasing it only empties the manager), and its Photon tick runs before the renderers' end-of-tick work, as the engine tick does in the world, so paused runtimes keep the last word. The pause of the editor preview follows its own preview clock (the film panel behind it does not count) and a backward move of that clock restarts the effect, so the playback of the editor is a function of the clock alone.
- Phase 4 (done): post effects of the editor preview keep going through the preview stack of the form (`PhotonPostEffects`, cropped HDR target): the scene is drawn first and the post pass of the form runs after it in the same `render3D`, so it processes a viewport that already has the particles. Photon raises a static flag while it draws a scene that sends the effects of anything without its own sink to its scene stack; the draw resets that flag even if it fails and drops what is left in the scene stack. A failing draw is caught once (`WARN` in `BBSPhoton/scene`) and the scene is silent from then on instead of taking the editor down. The temporary `BBSPhoton/scene` diagnostic is removed.
- Phase 5 (done, needs a CML build that has `Form.playsOnPreviewClock`): the preview clock of the form editor (the one of the modifiers tab) now also has its controls in the General tab of the forms that play on it (the Photon form), on the same clock, so both places show the same time and state. A form that answers `playsOnPreviewClock()` (`PhotonForm` does, with no `@Override` until the pinned host has the method) gets the clock time as its preview tick and the clock starts playing when the editor opens. In that preview the effect is a function of the clock, as it is of the film clock with film sync (`HostRenderAccess.editorClock`): it holds while the clock is paused, restarts when the clock goes back (the restart button) and catches up when it jumps ahead, with the fixed seed that sync mode uses.

## Editing in the world (F7)

With the world rendering of the model block editor on, the viewport does not draw the form: its block does, and that draw has no preview tick, so the effect used to run on real time and ignored the clock of the editor. The block holds the very form that is open (the palette gives the edited copy to it), so `WorldFormEditor` finds the editor from a `MODEL_BLOCK` draw by comparing the root form, and `WorldEditorClock` (one per renderer, with a version per host) gives the tick of that editor. From there it is the same as in the viewport: the effect is a function of the clock (`wantClock`), and it goes back to real time when the editor closes.

CML moves its clock when it draws the viewport, which it skips in F7 when the gizmos are hidden in the world (`gizmos_world_rendering` off). `WorldEditorClock` moves it in that case only, once it has stood still for 100 ms while playing. On BBS 2.5 and FS the clock is the one of the addon, moved by real time in any draw.

Only the client that has the editor open is affected: the other ones have their own copy of the form, with no editor behind it, and get the changes when the block is saved.

## Preview clock on BBS 2.5 and FS

Those hosts have no preview clock in their form editor (the `modifiers` of their JARs are camera clips). The addon keeps its own: `PhotonPreviewClock` (play, pause, restart, time and window, session only) in `PhotonPreviewClocks`, a weak registry by the form being edited, so every editor session has a new clock that plays as it opens. The controls (`PhotonClockControls`: play/pause, restart, scrub bar, window and tick) are built from elements every host has and come from `HostSections.previewClock()`, which on CML gives the host controls instead. `HostRenderAccess.addonPreviewClock()` tells which one a host uses. In the editor preview (`modelRenderer`) of such a host the tick of the effect is the time of that clock (`PhotonPreviewClocks.previewTick`, updated once per draw), and the effect is a function of it as with film sync. Space plays and pauses it from `UIPhotonForm`, whichever tab is open.

## Scrubbing (film sync and editor clock)

Going back to an earlier time restarts the runtime and simulates it again up to the new tick. Photon's own timeline does the same (`SceneView.simulateTo`: reset, emit, then `tickInternal` as many times as the target says, in one frame), so the addon does it the same way: the whole catch-up runs inside one frame (bounded by `MAX_STEPS_PER_FRAME`, 20000 ticks) and with `PhotonParticleManager.setFastSimulation` on for every tick but the last, which skips what only matters when drawn. Before, the catch-up was capped at 100 ticks per frame, so for a target past tick 100 the effect was drawn half built for several frames, which showed as the effect blinking or disappearing while the playhead was dragged back.

### A frozen effect shows its own tick

What Photon draws depends on the part of the tick the game is at. While the effect plays that is the smooth motion; while its clock is stopped that part keeps going from 0 to 1, so a frozen effect kept moving inside one tick. Two things depend on it:

- **The state between two ticks** (position, colour): every object takes its present state as its origin at the start of its tick, and a paused object is still ticked by its host, so this settles by itself within a tick. `PhotonRuntimeController.settle` does it at once for the particles of a `ParticleEmitter`.
- **What is worked out for the time of the frame**: the width, emission and UVs of a beam, the fading of the tails and the UVs of a trail, the size or UVs over the lifetime of a particle. No state of the object can hold it still.

Photon's own timeline has neither, since its manager passes no part of the tick when it is not playing. The addon does the same per effect: `settle` tells the executor that the effect is frozen (it is paused, the clock jumped, or a sampled tick has not moved for 120 ms), and `FrozenDrawMixin` draws the objects of a frozen effect with a part of 0. On 1.21.1 it wraps `RenderPassPipeline.renderQueuedPasses`, which draws the particles of every effect with the same pass at once, so the frozen ones are drawn apart from the live ones; on 26.1 each emitter gets the part on its own (`Emitter.extractBatches`). The mixin config is optional (`required: false`, `defaultRequire: 0`): with a Photon that changed those methods the effect is only drawn as before.

Photon stops its lights and Ara trails by the speed of the object. That cannot be used for the rest, because with film sync the speed is also zero between the ticks of a film that plays. Shaders that read the time of the world keep running while frozen, unless one of their variables is enabled in the Materials tab (then they are drawn at the time of the effect).

### Seeking back without a gap

Going back restarts the runtime, and `IFXObject.emit` puts each emitter (a vanilla `Particle`) into the waiting queue of its host: `ParticleManager.waitToAdded` in the editor scene, `ParticleEngine.particlesToAdd` in the game. A host makes the queue active at its next tick, up to 50 ms later, so the new runtime was not drawn for a few frames (and not at all while the playhead was dragged faster than 20 times a second). Photon's timeline has no gap because it ticks its manager while it simulates. `NativeParticleHosts.flush`, called right after the restart, does the move the tick would do for the emitters of that runtime only: through a manager subclass for the scene, and by taking them out of the engine's waiting queue (reflection on `particlesToAdd`, by the Photon accessor for the active map) for the game. If the field cannot be read the effect behaves as before. On 26.1 the same is done in that adapter: the scene manager keeps a private `ParticleEngine` of its own, so both hosts are engines; the waiting queue (`particlesToAdd`), the factory of the particle groups (`createParticleGroup`) and the engine of the scene manager are private and reached by reflection, and the emitter goes into its `ParticleGroup` through the Photon accessor. The editor scene is drawn on 26.1 as described above, so the flush applies to it too.
