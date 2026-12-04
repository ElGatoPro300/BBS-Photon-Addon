# Photon material tracks — blueprint (roadmap line L2)

> **Status:** blueprint, **not signed off**, nothing implemented (2026-12-04). Written against `master` at `4460c4f` (2026-11-23).
> **Goal:** every editable variable of every material of a Photon effect becomes a keyed track of the Photon form, grouped by material, with live preview in films — like the material inspector of the Photon editor, but driven by the film.
> **Related:** [photon-runtime-features.md](photon-runtime-features.md) (Stage 1 parameters, Stage 2 film clock), [ui-photon-editor.md](ui-photon-editor.md), and in BBS CML 3.0 the roadmap [shaders-and-photon-roadmap.md](https://github.com/ElGatoPro300/BBS-CML-3.0/blob/master/docs/plans/shaders-and-photon-roadmap.md) (line L2) and the research [shader-modifiers-research.md](https://github.com/ElGatoPro300/BBS-CML-3.0/blob/master/docs/architecture/shader-modifiers-research.md). Photon is studied for its architecture and public API only; no code is copied.
> **Pinned versions (addon `gradle/minecraft-targets.json`):** Photon `mc1.21.1-2.2.8`, LDLib2 `2.2.42`, KilaGraph `21.1.0.15` on 1.21.1; Photon `26.1.2.3` on 26.1.2. Everything below was read against Photon **2.2.8** (commit `08a7a86`).

## 1. What exists today

### 1.1 In the addon

- `PhotonForm.parameters` is a `PhotonValueList<PhotonBinding>`. A `PhotonBinding` is a generic union: `enabled`, `target` (object UUID), `property`, `kind`, `x`, `y`, `z`, `w`, `integer`, `color`, `flag`. Every field is a BBS Value, so every field is a track.
- The editor adds entries by hand: add → pick object → pick property (`UIPhotonRuntimePanel`, `PhotonObjectCatalog`).
- `PhotonRuntimeParameters` applies enabled entries to Photon **runtime slots** (`RuntimeBinding` → `RuntimeValue`) after Photon evaluates, and restores the authored values before the next evaluation. `PhotonRuntimeController.beforeEvaluation` / `afterEvaluation` call it.
- `CmlTrackGroups` gives the tracks a label, a colour and a group (`playback`, `parameters`, `anchors`, `post`) through the host's `TrackPresentation`.
- **Materials are not covered:** Photon's `RuntimeBinding` types are `INT`, `BOOL`, `FLOAT`, `NUMBER_FUNCTION`, `NUMBER_FUNCTION3`, `COLOR`; no material variable is exposed as a runtime binding.

### 1.2 In Photon 2.2.8

- **Where materials live:** each emitter (particle, trail, beam, Ara trail) has one renderer setting with a **list** of `MaterialSetting` (several materials per emitter are possible, and an effect has several emitters). Each `MaterialSetting` holds one `IMaterial` plus the slot's blend, cull and depth state.
- **A per-instance slot exists:** `emitter.runtime().renderer.materials` is a `RuntimeValue<List<MaterialSetting>>`. Setting it overrides the material list for that emitter instance only; clearing it falls back to the authored list. Materials are pass-level state: an overridden emitter gets its own render pass (Photon says the same for the renderer bindings it already exposes).
- **Material types and their editable values:**

| Type | Editable values | How they are stored | Equality |
|---|---|---|---|
| `ShaderGraphMaterial` | The graph's exposed variables that became a uniform or sampler: float, int, bool, vec2/3/4, colour (ARGB int), HDR colour, texture (`Sampler2DValue`), gradient, curve | `overrides` map by variable name, persisted as self-describing NBT (`overrides` compound) | By value (graph path + serialized overrides), so equal materials batch across effects |
| `TextureMaterial` / `SpriteMaterial` | Texture, HDR colour, discard threshold, HDR mode, pixel art, soft particles, lit particles | Configurable fields; `copy()` deep-copies the HDR colour | By identity |
| `CustomShaderMaterial` | The float / vec uniforms of a hand-written shader json, plus curve and gradient samplers | Inside an LDLib2 `LDShaderHolder`, persisted as `shaderData/uniforms`; deserializing **recompiles** | By identity |
| `KilaMaterial` | Many module fields (main texture, dissolve, distortion, fresnel, ramp...); `KilaParam` lists the drivable ones | Persisted fields per module | By identity |

- **No public per-variable setter** on `ShaderGraphMaterial`: the inspector row writes the private `overrides` map. The public route is the NBT round trip (`serializeAdditionalNBT` / `deserializeAdditionalNBT`), which resets the material's value store so it is rebuilt with the new overrides on the next draw.
- **Listing a graph's variables:** `ShaderGraphRuntime.get(path)` gives the graph model (`getGraphVariableModels()`: name, type, default) and the compiled shader (`uniformFields()`, `variableSamplers()`); Photon's inspector shows only variables present in the compiled shader.
- **Time:** Photon drives the vanilla `GameTime` its shaders read from the particle time, and `ShaderGraphMaterial` overrides KilaGraph's `kg_Time` with the same value, so material animation freezes and scrubs with the emitter. The addon's film sync (Stage 2) drives that particle time from the film.

## 2. Decisions (to sign off)

| # | Decision | Proposal |
|---|---|---|
| M-D1 | **Exposure** | **Automatic.** When the effect is chosen (or on a "Sync materials" action), every supported variable of every material gets an entry, **disabled by default**. An entry overrides Photon only while enabled; editing its value in the panel enables it. Untouched entries cost nothing and never split render passes. |
| M-D2 | **Identity of an entry** | Object UUID + renderer material slot index + variable name (+ material type). Survives reopening; a sync keeps matching entries and marks the rest as orphaned (shown, not deleted). |
| M-D3 | **Per instance, never shared** | The shared FX definition is never touched. For an emitter with at least one enabled entry, the adapter copies its material list once (`IMaterial.copy()`, a new `MaterialSetting` per slot with the same render state), writes the overrides on the copies and sets `runtime().renderer.materials`. Disabling the last entry clears the slot. |
| M-D4 | **Apply on change only** | The adapter keeps the last applied value per entry and touches a copy only when a value changed (the graph route rebuilds the material's value store). Animated values change every frame; constant overrides cost nothing after the first frame. |
| M-D5 | **Typed entries** | Unlike `PhotonBinding`, each entry only has the Values its kind needs (a float variable has one track, a vec3 three, a colour one...), so a material with twenty variables does not add 160 tracks. Implemented as one entry class per kind in a list whose factory reads the kind from the stored entry. |
| M-D6 | **Supported kinds (first pass)** | Float, int, bool, vec2/3/4, colour, HDR colour (colour + intensity), texture (a keyed string, stepped). **Not keyable:** gradient and curve variables are listed as read-only ("authored in Photon"). |
| M-D7 | **Timeline layout** | One group per material, nested under one group per FX object: "*Emitter name* › *Material n · type or graph name*" with one track per variable component. Uses the host's `TrackPresentation` (`groupId` + `parentId`); user-authored names are data and are shown as they are. |
| M-D8 | **Public API only** | `runtime()`, `RuntimeValue`, `IMaterial.copy()`, the NBT round trip, `ShaderGraphRuntime`. No reflection, unless a phase proves a public contract is missing and the decision is recorded (custom shader materials may need it, P7). |

**Open questions for sign-off:** M-D1 (automatic vs manual add), M-D5 (typed entries vs reusing the union entry), whether Kila (P8) is in scope, and whether textures (P6) are in scope for the first release.

## 3. Design

### 3.1 Domain (no Photon or Minecraft types)

- `PhotonForm.materials`: a `PhotonValueList` of material entries (new Value id, `photon_materials`; existing ids unchanged).
- Entry: `enabled`, `target` (object UUID), `slot` (int), `variable` (name), `materialType`, `kind`, display names cached for the timeline (object name, material label), and the typed Values of its kind.
- Pure helpers: entry identity, sync (merge a catalog snapshot into the list: add new, keep matching, flag orphans), value comparison for M-D4.

### 3.2 Adapters (client, Photon)

- `PhotonMaterialCatalog` (sibling of `PhotonObjectCatalog`): reads the **authored** FX without emitting: objects → emitters → renderer material slots → per-type variable descriptors (name, kind, default). One describer per material type, so a new type is one class.
- `PhotonRuntimeMaterials` (sibling of `PhotonRuntimeParameters`), owned by `PhotonRuntimeController`: per emitter instance, the copied list, the applied values and the slot override. `afterEvaluation` applies changed values; `reset` and `close` clear every slot; diagnostics list unresolved objects, slots and variables.
- One writer per material type (graph: NBT round trip of the overrides compound; texture / sprite: setters on the copy; custom shader and Kila: decided in P7 / P8).

### 3.3 Editor and timeline

- A **Materials** section in the Photon form editor: object → material slot → variables, each with the editor of its kind, an enable toggle, a reset to the authored value, and the orphan / unsupported markers.
- `CmlTrackGroups` gains the material groups (M-D7) and hides the Values a kind does not use.
- Live preview: the film editor evaluates the keys every frame and the adapter applies them on the next evaluation, so editing a key or scrubbing shows the result at once, like Photon's own inspector.

## 4. Phases

One phase per request; each compiles and keeps existing forms, films and tracks working.

| Phase | Level | Content | Done when |
|---|---|---|---|
| **P0** | Medium | **Read-only spikes** on `master` with Photon 2.2.8: (1) override `runtime().renderer.materials` with copies on one instance (CPU and GPU-instanced paths), check the separate pass, restore on clear; (2) graph override through the NBT round trip, its cost per changed frame; (3) a public way to set a `CustomShaderMaterial` uniform without recompiling (LDLib2 `LDShaderHolder`); (4) host `TrackPresentation` nesting with `parentId` and raw labels; keyed `ValueString` for textures; (5) `GameTime` / `kg_Time` with film sync on and off, while scrubbing and in the editor preview. Findings written into this blueprint. | Every decision above is confirmed or amended |
| **P1** | Medium | Domain: material entries (typed, M-D5), `PhotonForm.materials`, persistence and copy, identity and sync helpers. Nothing wired to Photon. | Old forms load unchanged; entries round-trip |
| **P2** | Medium | `PhotonMaterialCatalog` with the graph and texture / sprite describers; unsupported kinds reported. | Every material of a test effect is listed with its variables |
| **P3** | High | `PhotonRuntimeMaterials`: per-instance copies, slot override, apply on change, restore, diagnostics, hooked into `PhotonRuntimeController`; graph and texture / sprite writers. | An enabled entry changes one instance only and disabling it restores the authored look |
| **P4** | Medium | Sync on effect change and the Materials section of the editor (values, enable, reset, orphans). | Choosing an effect lists its materials; editing a value previews live |
| **P5** | Medium | Timeline: material groups nested under object groups, per-kind track filtering, labels. | Keyed variables appear grouped by material in films |
| **P6** | Medium | Textures and HDR colours: keyed texture string (stepped) with a picker of Photon texture locations; HDR colour as colour + intensity. | A texture swap and an HDR pulse can be keyed |
| **P7** | High | Custom shader materials, by the route P0 found (or listed as unsupported if none exists without reflection). | Their float / vec uniforms are keyable, or the limit is documented |
| **P8** | Medium-high | Kila materials: a curated set of fields (alpha, intensity, colours, dissolve, fresnel, distortion strengths, offsets), by the NBT route. Optional. | The curated Kila values are keyable, or the phase is dropped |
| **P9** | Low | Closure: update `photon-runtime-features.md`, `ui-photon-editor.md` and the README, translations in every bundled language, the in-game checklist. | Docs and checklist complete |

Rough size: about 9–10 phases (P7 and P8 are the uncertain ones).

## 5. Risks and edge cases

- **Rebuild cost:** the graph route rebuilds the material's value store on every changed value. Fine for a few animated variables per instance; many animated variables on many instances should be measured in P0 / P3. A public per-variable setter upstream would remove it.
- **Batching:** any enabled entry gives the instance its own render pass (by design of Photon's per-instance overrides). Several forms of the same effect with identical overrides do not merge, since each holds its own copies.
- **Mutation timing:** copies must be changed between frames, never while Photon builds the frame's passes (equality and hash drive the pass map).
- **Graph edits:** a renamed or retyped variable leaves an orphan; Photon itself drops overrides of the wrong type, so the writer must skip them too.
- **Shared slots:** two emitters may reference equal materials; copies are per emitter, so overriding one never affects the other.
- **Preview vs world:** the editor preview and the world run separate instances, each with its own copies.
- **26.1.2 target:** Photon `26.1.2.3` may differ; version-sensitive calls go through the existing platform adapters (`src/platform/mc121`, `mc26`).
- **Film time:** without film sync, `GameTime` follows each instance's own clock, so material animation does not match the film when scrubbing; the panel should hint at film sync when material tracks are keyed.

## 6. Verification

- Compile after each phase; old forms and films load unchanged; new entries round-trip.
- In game (manual): one effect with several emitters and several materials each; two instances with different overrides; enable, disable and reset; scrubbing with film sync on and off; editor preview vs world; export frame stepping; with and without Iris.
