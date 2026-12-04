# Photon material tracks — blueprint (roadmap line L2)

> **Status:** **complete (P0–P9 ✅), in-game verification pending** (section 9). Signed off as written (2026-12-04). **P0 ✅** (read-only findings, section 7; decisions amended), **P1 ✅** (domain, section 8), **P2 ✅** (catalog, section 8), **P3 ✅** (runtime, section 8), **P4 ✅** (editor panel, section 8), **P5 ✅** (timeline, section 8), **P6 ✅** (textures and HDR colours, section 8), **P7 ✅** (custom shader materials, section 8), **P8 ✅** (Kila materials, section 8), **P9 ✅** (closure and review, section 8). Written against `master` at `4460c4f` (2026-11-23).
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
- **Time (corrected by P0):** material shaders read the vanilla `GameTime`, and `ShaderGraphMaterial` sets KilaGraph's `kg_Time` from it. Photon sets `GameTime` from the particle time **only in its editor scene** (`PhotonParticleManager`). In the world, and so in films, `GameTime` is the world clock: material animation keeps running while the film is paused and does not follow scrubbing, even with the addon's film sync. See M-D9.

## 2. Decisions (to sign off)

| # | Decision | Proposal |
|---|---|---|
| M-D1 | **Exposure** | **Automatic.** When the effect is chosen (or on a "Sync materials" action), every supported variable of every material gets an entry, **disabled by default**. An entry overrides Photon only while enabled; editing its value in the panel enables it. Untouched entries cost nothing and never split render passes. |
| M-D2 | **Identity of an entry** | Object UUID + renderer material slot index + variable name (+ material type). Survives reopening; a sync keeps matching entries and marks the rest as orphaned (shown, not deleted). |
| M-D3 | **Per instance, never shared** | The shared FX definition is never touched. For an emitter with at least one enabled entry, the adapter copies its material list once and sets `runtime().renderer.materials`; disabling the last entry clears the slot. A slot's material may be a **library reference** (`UIResourceMaterial`), whose `copy()` only copies the reference: the adapter unwraps it (`getRawMaterial()`) and copies the real material, so the library material is never edited. The slot's render state is copied through `MaterialSetting`'s own serialization, then the material copy is set on it. |
| M-D4 | **Apply on change only** | The adapter keeps the last applied value per entry and touches a copy only when a value changed (the graph route rebuilds the material's value store). Animated values change every frame; constant overrides cost nothing after the first frame. |
| M-D5 | **Typed entries** | Unlike `PhotonBinding`, each entry only has the Values its kind needs (a float variable has one track, a vec3 three, a colour one...), so a material with twenty variables does not add 160 tracks. Implemented as one entry class per kind in a list whose factory reads the kind from the stored entry. |
| M-D6 | **Supported kinds (first pass)** | Float, int, bool, vec2/3/4, colour, HDR colour (colour + intensity), texture (a keyed string, stepped). **Not keyable:** gradient and curve variables are listed as read-only ("authored in Photon"). |
| M-D7 | **Timeline layout** | **One flat group per material** (the host has one level of groups per form; `parentId` nests a *track* under another track, not a group under a group): group title "*Emitter name* › *Material n · type or graph name*", one track per variable component, ordered by object then slot. Group id `bbs_photon:material.<n>`. Titles are user data: set through the addon's existing `CmlTrackGroups.finish` step, as it already does for track titles (a missing L10n key would also show as written). |
| M-D8 | **Public API only** | `runtime()`, `RuntimeValue`, `IMaterial.copy()`, the NBT round trip, `ShaderGraphRuntime`, and the addon's own `IMaterial` decorator (M-D9). No reflection: P0 found a public route for every first-release case. |
| M-D9 | **Material decorator (time and custom uniforms)** | An addon `IMaterial` that wraps a copied material: `begin()` calls the wrapped material, then writes per-instance uniforms on the returned shader before the draw: `GameTime` and `kg_Time` from the instance's film time (when material tracks are in use, or always while film sync is on; to confirm at sign-off), and the keyed uniforms of custom shader materials (whose LDLib2 holder is private). Runtime-only: never serialized, identity equality (own pass, as any override). Texture materials stay undecorated, since one Photon render path checks `instanceof TextureMaterial` (custom mask cutoff). |

**Sign-off (2026-12-04), accepted as written:** M-D1 automatic exposure with disabled entries; M-D5 typed entries; M-D9 film time written by the decorator for the instances whose materials are overridden (an emitter with at least one enabled material entry), using the film tick with film sync and the instance's own clock otherwise; textures (P6) are in scope; Kila (P8) stays optional and is decided when P8 is reached.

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
| **P0** ✅ | Medium | **Read-only spikes** on `master` with Photon 2.2.8: (1) override `runtime().renderer.materials` with copies on one instance (CPU and GPU-instanced paths), check the separate pass, restore on clear; (2) graph override through the NBT round trip, its cost per changed frame; (3) a public way to set a `CustomShaderMaterial` uniform without recompiling (LDLib2 `LDShaderHolder`); (4) host `TrackPresentation` nesting with `parentId` and raw labels; keyed `ValueString` for textures; (5) `GameTime` / `kg_Time` with film sync on and off, while scrubbing and in the editor preview. Findings written into this blueprint. | Every decision above is confirmed or amended |
| **P1** ✅ | Medium | Domain: material entries (typed, M-D5), `PhotonForm.materials`, persistence and copy, identity and sync helpers. Nothing wired to Photon. | Old forms load unchanged; entries round-trip |
| **P2** ✅ | Medium | `PhotonMaterialCatalog` with the graph and texture / sprite describers; unsupported kinds reported. | Every material of a test effect is listed with its variables |
| **P3** ✅ | High | `PhotonRuntimeMaterials`: per-instance copies (with library references unwrapped), slot override, apply on change, restore, diagnostics, hooked into `PhotonRuntimeController`; graph and texture / sprite writers; the material decorator with film time (M-D9). | An enabled entry changes one instance only and disabling it restores the authored look |
| **P4** ✅ | Medium | Sync on effect change and the Materials section of the editor (values, enable, reset, orphans). | Choosing an effect lists its materials; editing a value previews live |
| **P5** ✅ | Medium | Timeline: one flat group per material (M-D7), per-kind track filtering, labels. | Keyed variables appear grouped by material in films |
| **P6** ✅ | Medium | Textures and HDR colours: keyed texture string (stepped) with a picker of Photon texture locations; HDR colour as colour + intensity. | A texture swap and an HDR pulse can be keyed |
| **P7** ✅ | Medium | Custom shader materials through the decorator (M-D9): describer from the shader's float / vec uniforms (engine names excluded), values written after `begin()`. | Their float / vec uniforms are keyable |
| **P8** ✅ | Medium-high | Kila materials: a curated set of fields (alpha, intensity, colours, dissolve, fresnel, distortion strengths, offsets), by the NBT route. Optional. | The curated Kila values are keyable, or the phase is dropped |
| **P9** ✅ | Low | Closure: update `photon-runtime-features.md`, `ui-photon-editor.md` and the README, translations in every bundled language, the in-game checklist. | Docs and checklist complete |

Rough size: about 9–10 phases (P7 and P8 are the uncertain ones).

## 5. Risks and edge cases

- **Rebuild cost:** the graph route rebuilds the material's value store on every changed value. Fine for a few animated variables per instance; many animated variables on many instances should be measured in P0 / P3. A public per-variable setter upstream would remove it.
- **Batching:** any enabled entry gives the instance its own render pass (by design of Photon's per-instance overrides). Several forms of the same effect with identical overrides do not merge, since each holds its own copies.
- **Mutation timing:** copies must be changed between frames, never while Photon builds the frame's passes (equality and hash drive the pass map).
- **Graph edits:** a renamed or retyped variable leaves an orphan; Photon itself drops overrides of the wrong type, so the writer must skip them too.
- **Shared slots:** two emitters may reference equal materials; copies are per emitter, so overriding one never affects the other.
- **Preview vs world:** the editor preview and the world run separate instances, each with its own copies.
- **26.1.2 target:** Photon `26.1.2.3` may differ; version-sensitive calls go through the existing platform adapters (`src/platform/mc121`, `mc26`).
- **Film time:** in the world `GameTime` is the world clock (P0), so without the decorator material animation runs during a paused film and ignores scrubbing. The decorator needs an instance time that is deterministic for scrubbing: the film tick with film sync, the instance's own clock otherwise (then the panel hints at film sync).
- **Decorator and Photon internals:** Photon checks `instanceof TextureMaterial` in one render path and unwraps `UIResourceMaterial` there; a decorated material hides its type from those checks, hence texture materials stay undecorated.

## 6. Verification

- Compile after each phase; old forms and films load unchanged; new entries round-trip.
- In game (manual): one effect with several emitters and several materials each; two instances with different overrides; enable, disable and reset; scrubbing with film sync on and off; editor preview vs world; export frame stepping; with and without Iris.

## 7. P0 findings (read-only, 2026-12-04)

Read against Photon 2.2.8 (`08a7a86`), KilaGraph `1.21` branch, LDLib2 `1.21` branch, the addon's `master` and the BBS CML 3.0 host. Nothing was run; in-game confirmation comes with P3.

1. **Per-instance material slot — confirmed.** `RendererSetting.Runtime.hasOverride()` counts an overridden `materials` slot; each emitter runtime then creates its own override render pass (`createRenderPass(renderer)`) and, when the slot is cleared, tears it down (`clearInstance()`, which also frees the GPU-instancing resources). Passes are keyed by the **effective** values (`effectiveEquals`), so two instances with equal copied graph materials still merge (graph materials compare by value), while texture and custom shader copies compare by identity.
2. **Library references — new constraint.** A slot may hold a `UIResourceMaterial`, a live reference into Photon's material library. Its `copy()` returns another reference, so writing to "the copy" would edit the shared library material. Unwrap with `getRawMaterial()` before copying (now part of M-D3). The instance then stops following library edits until the copy is rebuilt (after a resource reload, or when the raw material changes identity).
3. **Graph overrides through NBT — cheap.** `deserializeAdditionalNBT` resets the material's value store; the next draw rebuilds a `KGMaterialValues`, which is two small CPU maps (no GL resources), and reapplies every override. Cost is per changed value set, not per frame; acceptable for animated variables. Variables are listed from `ShaderGraphRuntime.get(path)` (graph model + compiled `uniformFields()` / `variableSamplers()`), all public.
4. **Custom shader materials — no public holder, but a public route.** `CustomShaderMaterial` keeps its `LDShaderHolder` private, its `copy()` compiles a new program (twice: constructor and deserialization), and its NBT route recompiles, so per-frame NBT is ruled out. LDLib2's holder applies `addDynamicUniform` consumers inside `LDShaderInstance.apply()`, but there is no public way to reach the holder. Route chosen: the addon's decorator (M-D9) writes the uniforms on the `ShaderInstance` returned by `begin()` before the draw.
5. **Host timeline.** Groups are one level per form (`groupId`); `parentId` nests a track under another track, not groups under groups: hence the flat material groups of M-D7. `L10n.lang` with a missing key returns a key whose text is the key itself, and the addon already sets raw track titles in `CmlTrackGroups.finish`. `ValueString` is keyable (`KeyframeFactories.STRING`, stepped), so texture tracks need no new factory.
6. **Time — correction.** `RenderSystem.setShaderGameTime` from the particle time is called only by Photon's editor-scene particle manager. In the world, `GameTime` (and `kg_Time`, derived from it) is the world clock, so material animation in films does not pause or scrub with the film, with or without film sync. Fixed by M-D9.
7. **Not checked:** the 26.1.2 Photon (`26.1.2.3`); version-sensitive calls stay behind the platform adapters. Kila materials (P8) were not studied beyond `KilaParam` and their persisted fields.

## 8. Phase notes

### P1 — domain (2026-12-04)

- **Classes** (package `forms`, no Photon or Minecraft imports): `PhotonMaterialKind` (the kinds and the ids of their Values), `PhotonMaterialValue` (immutable snapshot, compared by content), `PhotonMaterialKey` (target, slot, material type, variable, kind), `PhotonMaterialDescriptor` (what the catalog of P2 will produce), `PhotonMaterialEntry` (the keyed entry), `PhotonMaterialSync` (merge a catalog snapshot into the list). `PhotonForm.materials` is a new list with the Value id `photon_materials`; no existing id changed.
- **Typed entries:** the host list creates an entry before reading its data, so an entry configures the Values of its kind in `fromData` and `copy` (reading `kind` first), then fills them. Identity and display fields are persisted but `invisible()`, so only `enabled` and the typed Values become tracks.
- **Numbers as doubles:** a snapshot carries its components as doubles, so ints and ARGB colours stay exact next to floats (an ARGB packed into float bits could turn into a NaN and lose its payload).
- **Append-only sync:** keyed film tracks address an entry by its index, so sync never reorders or deletes: new variables are appended (disabled, with their authored value), existing ones only get their display names refreshed, and entries no longer described are returned as orphans and left in place. A variable whose type changes gets a new entry (its key includes the kind) and the old one becomes an orphan. Deleting entries is left to the user in the panel (P4), with the same index caveat the parameter list already has.
- **Checks:** compiled with `./gradlew compileJava`; 23 plain-Java checks (typed Values, persistence round trip, list copy, sync idempotence, renames, orphans, wrong-kind writes, track visibility) run against the built classes and the pinned host jar, outside the repository. `PhotonForm` itself needs the host settings loaded, so the checks exercise the list on its own.

### P2 — catalog (2026-12-04)

- **Split by platform:** `PhotonMaterialCatalog` and `PhotonMaterialSnapshot` (main) hold no Photon material types; the reading lives in the platform adapter `NativePhotonMaterials` (same pattern as `NativePhotonAssets`). The 1.21.1 adapter (Photon 2.2.8) has the implementation; the 26.1.2 adapter returns an empty snapshot until Photon's material API on that line is checked, so both targets build.
- **Walk:** the authored effect's objects; for the four emitter types (particle, trail, beam, Ara trail) the authored renderer material list (`config.renderer.getMaterials()`, `getConfig()` for the beam). No runtime is created on the shared effect.
- **Library references** are unwrapped before describing; the material label is then the library path, otherwise the graph path or the texture location.
- **Shader graph materials** (`NativeGraphMaterials`): the graph's variables that became a uniform or sampler of the compiled shader, as Photon's inspector shows them. The authored value is the material's override, read from its public NBT, when it exists and has the default's type, else the graph default. Float, int, colour (an Integer on a `vec4` uniform), bool, vec2/3/4, HDR colour and texture (`Sampler2DValue` location) are described; gradients and curves are reported unsupported.
- **Texture materials** (`NativeTextureMaterials`): `texture`, `hdr` and `discard_threshold` through the public getters. **Sprite materials**: only the sprite location; their HDR colour and threshold have no public accessor and are reported unsupported.
- **Custom shader and Kila materials** are reported as unsupported material types until P7 and P8.
- **Checks:** `./gradlew compileJava` for 1.21.1 and `-Pmc=26.1.2` both compile. Reading a real effect needs Photon and the render thread, so the listing of a test effect is seen in game once the panel of P4 shows it.

### P3 — runtime (2026-12-04)

- **Classes:** `PhotonRuntimeMaterials` (main, owned by `PhotonRuntimeController`) delegates to the platform adapter `NativePhotonMaterialRuntime`; the 1.21.1 adapter adds `NativeMaterialWriters` and `NativeTimedMaterial`. The 26.1.2 adapter is a no-op until Photon's material API on that line is checked.
- **Hook:** the controller applies the enabled entries every render, right after the parameters, with the film time when film sync drives the instance (`tick * speed + offset`, fractional for smooth animation) or `NaN` otherwise. A restart (`reset`) and `close` clear every overridden slot; a new runtime also drops the old copies.
- **Per emitter, per slot:** for an emitter with at least one enabled entry, the authored material list is copied once; only the slots holding entries get a copy of their real material (library references unwrapped) wrapped in a new `MaterialSetting` with the authored slot's render state (blend factors, cull, depth test and mask, render state source). The list is set on `runtime().renderer.materials`. An emitter whose last entry is disabled has its slot cleared, which drops Photon's override render pass; a slot whose entries are all disabled goes back to the authored values.
- **Writers** (apply on change: a slot is rewritten only when its value set differs from the last one):
  - graph: the original's serialized overrides plus the entry values, given back through `deserializeAdditionalNBT`; textures keep the authored sampler's filter, address and mip settings with the new location;
  - texture: `setTexture`, `setHdr`, `setDiscardThreshold`, each falling back to the original's value;
  - sprite: `spriteLocation`.
- **Film time (M-D9), adjusted:** writing `GameTime` on the shader after `begin()` does not work, because the draw's `setDefaultUniforms` sets it again from `RenderSystem`. The decorator sets the **render system's shader game time** in `begin()` (before the material builds its shader, so the graph's `kg_Time` follows it too) and restores it in `end()`; Photon calls both around each material draw (CPU and instanced paths). Without film sync the clock is the emitter's own age (`getAgeF()`). Texture copies stay undecorated (the `instanceof TextureMaterial` check), so texture materials keep the world clock; their shaders are not animated by time.
- **Checks:** both targets compile (`compileJava` and `-Pmc=26.1.2`). Behaviour needs Photon and an enabled entry, which the panel of P4 provides; the in-game check of P3 happens with P4.
- **Known limits:** a Photon resource reload while an instance holds copies keeps the old copies until the effect restarts; the graph writer reads the original's overrides once per changed value (fine for a few animated variables, to measure with many).

### P4 — editor panel (2026-12-04)

- **Materials panel** (`UIPhotonMaterialsPanel`, icon `MATERIAL`, registered after Parameters). It extends `UIPhotonRuntimePanel`, whose build step and helpers are now `protected` (no behaviour change for the existing sections), so the two panels share their controls.
- **Sync on open:** building the panel (opening it, switching forms, or the "Sync materials" button) reads the catalog of the current effect and merges it into the entries; nothing is removed, so a changed effect leaves its old entries as orphans. With no effect chosen the panel says so.
- **Layout:** one section per material slot, in catalog order, titled "*object* › material *n* · *label*" (a formatted key; the names are user data). Each variable has an enable toggle labelled with the variable's name, the editors of its kind (trackpads for numbers and vector components, integer trackpads for ints, a toggle for bools, an ARGB colour picker for colours, colour plus intensity for HDR colours, a text box for textures; the texture picker comes with P6), and "Reset to the authored value", which also disables the entry. **Editing any value enables the entry**, so the instance shows it at once.
- **Unsupported** variables and material types are listed with a localized reason (gradient, curve, graph unavailable, material type, not exposed by Photon, value type). **Orphans** are listed with a remove button and a warning that removing one moves the keys of the entries after it.
- **Strings:** 20 keys under `bbs_photon.materials.*` in all 22 bundled languages; placeholder counts checked against English.
- **Builds:** CML 1.21.1, CML 26.1.2, FS 2.7 and BBS 2.5 compile. On 26.1.2 the catalog is empty, so the panel shows "no editable material variables".

#### In-game checklist (P3 + P4)

1. Open a Photon form with an effect that uses a shader graph material: the Materials panel lists its variables, grouped by material; a texture material lists texture, HDR colour and discard threshold.
2. Edit a float or colour variable: the entry enables itself and the effect changes live in the editor preview and in the world.
3. Two forms with the same effect: editing one does not change the other, nor the effect in Photon's editor.
4. Disable the entry, or use Reset: the effect goes back to its authored look.
5. Key a variable in a film; play, pause and scrub: the value follows the keys. With film sync on, a time-animated graph material freezes when paused and follows scrubbing; with it off, it follows the emitter's age.
6. A slot that references a library material: editing the instance never changes the library material (check another effect that uses it).
7. Change the form's effect: the old entries appear as orphans; removing one works.
8. Repeat 1–5 with Iris on.

### P5 — timeline (2026-12-04)

- **Where:** `CmlTrackGroups` (CML host), which the addon's timeline mixin already consults for every Photon track. Stored paths, channels and keys are unchanged; only the presentation is added.
- **Groups:** every track under `photon_materials` goes to one flat group per material slot, id `bbs_photon:material.<object uuid>.<slot>` (sanitized to the characters the host accepts), teal colour. The host creates the group with the `bbs_photon.materials.title` key; `finish` then titles it with the formatted `bbs_photon.materials.slot` key ("*object* › material *n* · *label*", names as user data).
- **Tracks:** titled "*variable* · *component*" (Override enabled, Value / X, Y, Z, W, colour, intensity, texture), ordered by entry and then by the entry's enable flag and its components. Per-kind filtering needs nothing here: typed entries only hold the Values of their kind, and the identity fields are invisible.
- **Lookup:** the entry of a track is found through the Value's parents, so tracks of a Photon form inside a body part work too.
- **Builds:** CML 1.21.1, CML 26.1.2, FS 2.7 and BBS 2.5 compile. Seeing the groups needs a film with keyed material entries; add to the in-game checklist: "keyed material variables appear in one group per material, titled with the object and the material, with one track per component".

### P6 — textures and HDR colours (2026-12-04)

- **Most of it was already in place:** texture variables are a `ValueString`, keyed with the host's string factory (stepped, no new factory); HDR colours are an ARGB colour plus an intensity, described (P2), written (P3) and edited (P4) as such.
- **Texture picker:** a "Choose texture" button under each texture variable opens the host's searchable list with every `.png` under `textures/` in the loaded resources (mods, resource packs, LDLib2's asset folder where Photon's textures live), as `namespace:textures/...png`, the form texture and shader graph materials store. Choosing one writes the location and enables the entry. `PhotonTextureCatalog` (main) delegates to the platform adapter `NativePhotonTextures` (`ResourceLocation` on 1.21.1, `Identifier` on 26.1.2).
- **Sprites** keep the text box only: a sprite material names a sprite of an atlas, not a texture file.
- **Panel:** the runtime panel's `choose` gained an `IKey` title overload, so the Materials panel titles its list with its own key.
- **Strings:** 2 keys (`pick_texture`, `textures`) in all 22 bundled languages.
- **Builds:** CML 1.21.1, CML 26.1.2, FS 2.7 and BBS 2.5 compile. In-game checklist addition: "choosing a texture swaps it live; keying two textures in a film switches between them at the key, without blending".

### P7 — custom shader materials (2026-12-04)

- **Describing** (`NativeCustomShaderMaterials`): the material's public serialization (`shaderData.uniforms`) already lists exactly the editable uniforms (LDLib2's holder leaves out the engine-managed ones: matrices, fog, screen size, game time, colour modulator, `U_*`; Photon also drops the dynamic-light uniforms of lit shaders), with their current values. One to four floats become FLOAT / VEC2 / VEC3 / VEC4, a single int becomes INT, and a uniform recorded in `hdrUniforms` becomes an HDR colour. Int vectors and matrices are reported as unsupported value types. No shader json is parsed.
- **Writing:** a custom shader copy compiles its own program, once per instance, when its first entry is enabled. Its values are written on the shader the material returns from `begin()`, right before the draw, by the decorator (`NativeTimedMaterial` now takes an optional uniform writer): the authored values first, then the enabled ones over them, so a disabled entry goes back to its authored value; no allocation per draw. HDR colours are uploaded premultiplied with alpha 1, as LDLib2 does.
- **Why at the draw:** the material keeps its LDLib2 shader holder private, and its NBT route recompiles the program, so neither can carry per-frame values; the uniforms of the returned shader can, and nothing after `begin()` (the holder's dynamic uniforms are only Photon's own) overwrites them.
- **Kila** is now the only material type reported as unsupported (P8).
- **Builds:** CML 1.21.1, CML 26.1.2, FS 2.7 and BBS 2.5 compile. In-game checklist addition: "a custom shader material lists its float / vec uniforms; editing one changes only that instance; disabling it restores the authored value".

### P8 — Kila materials (2026-12-04)

- **Route changed from the plan (NBT) to direct fields:** Kila keeps its values in public fields and stages them as uniforms in every module's `apply()` at each draw, so `NativeKilaMaterials` writes the instance's copy directly; no NBT round trip and no recompilation. The copy shares Kila's compiled programs, since its layout is unchanged.
- **Curated set** (`NativeKilaMaterials.FIELDS`), only values that change no program variant: `color`, `back_color` (double-sided only), `emission`, `alpha`, `intensity`, `alpha_clip`, `main.offset_u` / `offset_v`, `dissolve.progress` / `edge_width` / `softness` / `edge_color`, `fresnel.strength` / `power` / `color`, `distortion.strength`, `ramp.offset` / `intensity`, `vertex_offset.strength`, `screen_distortion.strength`. A module's variables are listed only while the module is on. Module switches, textures, modes and frame rates stay in Photon (they select program variants).
- **Drivers:** a driven value (alpha, intensity, the strengths, progress...) exposes its base value; when Photon drives it from particle data, that is the value its scale applies to.
- **Restoring** a disabled entry copies the original's value; HDR colours are copied as objects, so their float channels are not rounded through 8-bit ARGB.
- Kila copies are wrapped in the time decorator (M-D9), so their time-based effects (scroll, flow, flipbook by time) follow the film time with film sync.
- Variable names are shown as identifiers (`dissolve.progress`), as graph and uniform names are.
- **Builds:** CML 1.21.1, CML 26.1.2, FS 2.7 and BBS 2.5 compile. In-game checklist addition: "a Kila material with dissolve on lists `dissolve.progress`; keying it from 0 to 1 in a film dissolves only that instance".

### P9 — closure and review (2026-12-04)

- **Docs:** `photon-runtime-features.md` (a Material tracks section), `ui-photon-editor.md` (the Materials panel) and the README point here. Strings: 22 keys under `bbs_photon.materials.*` in all 22 bundled languages, placeholder counts checked.
- **Review fixes:**
  - **Crash risk (custom shaders):** an enabled entry left from an older version of a custom shader (a `vec3` uniform that became a `float`, a float that became an int) would call `Uniform.set` with more components than the uniform holds, or into the float buffer of an int uniform, which is null: an exception in the render. Values are now written only when their kind is the kind the material declares for that uniform.
  - **Wrong values (texture, sprite):** an entry left from another material type in the same slot could feed a value of the wrong kind; the writers now take a value only with the expected kind.
  - **Needless override pass:** an emitter whose enabled entries all point at slots the addon cannot copy got its material list replaced by an identical one, and so its own render pass; it now keeps the authored list.
  - **Accidental orphans:** when the catalog lists nothing (an effect that failed to load, the 26.1.2 target), opening the panel no longer syncs, so saved entries are not shown as orphans the user could delete.
  - **Null HDR colour (texture):** the texture writer restored the original HDR colour without the null check the catalog has; it now leaves it alone when the original has none.
  - **Paused form with film sync:** the particles freeze (the simulation target stops) but the material time kept following the film tick; it now uses the frozen target too, so materials freeze with the particles.
- **Builds:** CML 1.21.1, CML 26.1.2, FS 2.7 and BBS 2.5 compile.

## 9. In-game checklist

Run in the NeoForge development client (CML), with Iris off, then repeat 1–6 with Iris on.

1. A Photon form whose effect uses a shader graph material: the Materials tab lists its variables, one section per material slot; a texture material lists texture, HDR colour and discard threshold; a custom shader lists its float / vec uniforms; a Kila material lists its curated values (module values only while the module is on).
2. Edit a float, a colour and an HDR colour: each entry enables itself and the effect changes live in the editor preview and in the world.
3. "Choose texture" swaps a texture live; sprites only show the text box.
4. Two forms with the same effect: editing one changes neither the other nor the effect in Photon's editor; a slot referencing a library material never changes the library material.
5. Disable an entry, or use Reset: the authored look comes back (for every material type).
6. In a film, key a variable, a texture (stepped) and a Kila `dissolve.progress` from 0 to 1; play, pause and scrub: the values follow the keys. With film sync on, a time-animated material freezes when paused and follows scrubbing; with it off it follows the emitter's age.
7. The timeline shows one group per material, titled with the object and the material, with tracks named "*variable* · *component*".
8. Change the form's effect: the old entries appear as orphans and can be removed; an effect that fails to load shows no orphans.
9. FS 2.7 and BBS 2.5 hosts: the Materials tab opens and edits apply (the CML-only timeline grouping does not apply there).

