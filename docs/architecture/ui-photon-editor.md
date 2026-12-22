# Photon editor UI

## Role

Client UI that edits `PhotonForm` Values and customizes film keyframe editing for `photon_fx`.

| Class | Role |
|-------|------|
| `UIPhotonForm` | `UIForm<PhotonForm>` — registers default panel + standard form panels |
| `UIPhotonFormPanel` | Effect tab: effect picker, freeze, clock, speed and seed, and the signals of the effect and diagnostics (folded) |
| `UIPhotonOptionsPanel` | Base of the tabs that depend on the effect: when they are built again, and the widgets they share |
| `UIPhotonBindingsPanel` | Base of the tabs with a list of bindings (a property and the value it is given) |
| `UIPhotonObjectsPanel` | Objects tab: the properties of the objects of the effect (parameters) and the part of the model they follow (anchors) |
| `UIPhotonFilterPanel` | The screen filter: a post effect the form adds, apart from the ones of the effect |
| `PhotonObjectNames` | Names of objects and properties for the user, instead of UUIDs and paths |
| `UIPhotonMaterialsPanel` | Materials tab: every editable variable of every material of the effect, one section per material slot ([material tracks blueprint](photon-material-tracks-blueprint.md)) |
| `UIPhotonFxKeyframeFactory` | Keyframe editor widget for `photon_fx` string tracks |

## Tabs

The form has four tabs of its own, before the General and Modifiers ones of the host: **Effect**, **Materials**, **Objects** and **Screen filter**. They follow what the user acts on, not how it is stored: playback belongs to the effect, and parameters and anchors both change an object of it. The lists stay separate in the form (`photon_parameters`, `photon_anchors`), so the Objects tab shows them under their own headings and the track groups of the timeline are the same as before.

## Effect tab

- **Pick effect** — the button shows the id of the chosen effect (or asks for one); it opens `UIListOverlayPanel` listing FX ids from:
  1. Photon `FXHelper.listAllFX()` through `PhotonFxBridge` — primary source; includes loose `.fx`, mods, resource packs, LDLib2 resources, and mounted **`.fxpack`** ids.
  2. Compatibility fallback from BBS resource links under `photon/…` ending in **`.fx`**.
  3. Compatibility fallback from files under `ldlib2/assets/photon/fx` ending in **`.fx`** (recursive).
- **Folder actions** — two folder icons:
  1. Loose FX folder: `ldlib2/assets/photon/fx`
  2. FX pack folder: Photon `FXPacks.getFxPacksDir()` (normally `photon/fxpacks`)
- **Freeze effect** — `UIToggle` that writes `form.paused` (also in the world and in films, unlike the preview clock above it).
- Labels via `L10n.lang("bbs_photon.ui.*")`.

The tabs of the runtime read `PhotonObjectCatalog` and Photon's post-effect schema for what can be chosen, and typed controls edit BBS Values. The diagnostic monitor displays the current renderer's latest signal history, unresolved bindings and catch-up counter. See [runtime features](photon-runtime-features.md) for authoring instructions and synchronization limits.

What the tabs show follows these rules:

- **One control per choice.** An object, a property, an attachment or a filter is a button that shows what is chosen and opens the list. A texture keeps a text box, since any path can be written, with a search icon next to it.
- **Names, not ids.** An object is shown by its name (with the start of its UUID when names repeat, or a notice when the effect no longer has it) and a property by the name Photon gives it, after its module. The stored UUID and path are unchanged. Photon only ships those names in English and Chinese.
- **Titles say what the entry is:** *object › property* for a parameter, *object › attachment* for an anchor.
- **One number is "Value", a vector is a row** with the axes told apart by colour and tooltip. The timeline follows the same names.
- **Removing and resetting are icons** in the row of the toggle of the entry.
- **What has no effect is locked:** the speed without its override, the seed without a fixed seed or film sync (film sync always uses it), adding an object entry without an effect, adding a filter parameter when the filter has none.
- **What few users need starts folded:** signals and diagnostics, and the variables that cannot be edited (`HostSections.createFolded`).
- **Long texts are `UIText`,** which wraps; a `UILabel` is cut at the width of the panel.

Choosing a screen filter enables it. Section ids include the tab and the entry Value id, so the fold state survives a rebuild on CML; it belongs to CML's editor layout settings.

Verified in the NeoForge development client before the tabs were reorganized (the present ones are compiled, not yet checked in game): all five tabs construct and display their icons; add/remove actions update parameter, anchor and post-parameter Values; fold state survives rebuilding; a header mouse event collapses and reflows its group; scrolling reaches the last parameter action. Screenshots and development-only probes are kept in ignored `build/validation`. No FX clock, renderer, dependency or saved form format changes are involved.

Effect ids remain the same `namespace:path` strings stored in `photon_fx`; `.fxpack` simply mounts more `assets/<namespace>/fx/<path>.fx` resources into Photon.

Do not start Photon runtimes from the panel. Preview rendering goes through `PhotonFormRenderer.renderInUI`.

## Materials panel

- Extends `UIPhotonOptionsPanel` and uses CML's material icon.
- Drawing it for the first time syncs the effect's material catalog into `form.materials`; an editor whose Materials tab is never opened adds nothing to the form (append-only; entries are never reordered or deleted by the sync, since keyed tracks address them by index). When the catalog lists nothing (an effect that failed to load, or the 26.1.2 target), it does not sync and shows no orphans.
- One section per material slot, titled "*object* › material *n* · *label*"; per variable an enable toggle named after the variable, the editors of its kind (numbers, vectors, ints, bools, ARGB colours, HDR colour plus intensity, texture text box with a search icon for non-sprite materials) and an icon that resets it to the authored value. Editing a value enables its entry.
- Unsupported variables are listed with a localized reason in a folded section; orphaned entries can be removed (with a warning that later keys move).
- There is no sync button: the panel is built again on its own (see below).
- The timeline of a film lists the tracks of a material variable only while its entry is enabled or one of its tracks has keys (`PhotonTrackEntry.isListed`, `PhotonTrackList.getTrackPaths(hasKeys)`). The animation state editor of CML does not say which tracks have keys, so it still lists them all.
- Strings: `bbs_photon.materials.*` in all bundled languages.

## When a panel is built again

`UIPhotonOptionsPanel` (and so every tab that extends it) builds its options when it is drawn and they may be outdated: `startEdit` marks them, and `isOutdated` compares the effect id and the identity of the definition Photon has loaded. Photon drops its loaded effects when one is exported (loose file or pack) and when the resources are reloaded, so a new definition means the effect may have changed. A library material or a shader graph saved in Photon without exporting does not drop the effect; that is covered by building the panel again when it was not drawn for a second (another tab, or the Photon editor screen). An effect that failed to load is not asked for on every frame, since Photon would read and log it each time; it is tried again when the tab comes back.

## Values and entries of the lists

- Choosing a property fills the entry with the value the effect has authored (`PhotonBindingValues`), so it changes nothing until it is edited. A curve or a random range is read at its middle: a binding holds one constant, so on those the effect does change to that constant.
- The tracks of a film address the entries of a list by their place, so removing one moves the keyframes of the later ones. `removeEntry` asks first when there are later entries, for parameters, post parameters, anchors and orphaned materials.

## Keyframe factory

Registered through CML 3.0's `RegisterKeyframeEditorsEvent.registerProperty("photon_fx", ...)`. CML resolves bodypart property paths to their leaf name. Other string properties keep the host's standard editor.

This lets the film timeline pick Photon FX the same way as the form panel.

The keyframe picker uses the same `PhotonFxDiscovery` helper as the form panel. It refreshes on open instead of keeping a separate static cache, so ids mounted after a resource reload (F3+T) can appear without restarting the editor.

Host keyframe concepts: [BBS keyframes.md](https://github.com/ElGatoPro300/BBS-CML-EDITION/blob/master/docs/architecture/keyframes.md).

## Localization keys (examples)

Keys live under `assets/bbs_photon/strings/` (e.g. `en_us.json`, `es_es.json`, …):

- `bbs_photon.ui.panel_title`
- `bbs_photon.ui.pick_effect`
- `bbs_photon.ui.paused`
- `bbs_photon.ui.select_effect`
- `bbs_photon.ui.open_fx_folder`
- `bbs_photon.ui.open_fxpack_folder`

Add new keys for any new widget copy; keep all bundled languages in sync when possible.

All 22 languages listed in CML 3.0's `assets/bbs/assets/languages.json` are bundled with the same keys: `ar_ar`, `az_az`, `de_de`, `en_us`, `es_es`, `fa_ir`, `fr_fr`, `he_il`, `hu_hu`, `id_id`, `ko_kr`, `pl_pl`, `pt_br`, `pt_pt`, `ru_ru`, `th_th`, `tr_tr`, `uk_ua`, `ur_pk`, `vi_vn`, `zh_cn`, and `zh_tw`. Files use UTF-8; preserve Unicode characters when editing through shell scripts. The addon registration retains the English fallback for languages supplied by external resource packs.

## Hard rules

- No hardcoded English in panels.
- Do not rename `photon_fx` sheet id without migrating film data + factory matcher.
- Effect filesystem layout may change with LDLib2 / Photon `2.2.x` — verify paths when bumping (see [photon2-compat-plan.md](photon2-compat-plan.md)).
- Keep effect discovery centralized in `PhotonFxDiscovery`; do not duplicate scan/list logic in the panel and keyframe factory.

## Related

- Form Values: [photon-form.md](photon-form.md)
- Registration: [bbs-addon-hooks.md](bbs-addon-hooks.md)
- Preview draw: [photon-renderer.md](photon-renderer.md)

## Keyframe editors of the tracks

A track gets the editor of what it holds, not the one of how it is stored (`PhotonKeyframeEditors`, CML and FS):

| Track | Editor |
|---|---|
| `photon_fx` | text + effect picker |
| `photon_post_effect` | text + post effect picker (same list as the Post tab) |
| `color` of a parameter or of a material variable | colour picker with alpha: the host one when the value is a `ValueColor`, the addon one (`UIPhotonColorKeyframeFactory`) when it is still an integer (see below) |
| `texture` of a material variable (not a sprite) | text + texture picker |
| `attachment` of an anchor | text + attachment picker (same list as the Objects tab: bones and body parts of the whole model) |
| the rest | the host editor of their type (number, toggle, transform...) |

The names `color`, `texture` and `attachment` may be shared with tracks of other forms, so those editors check that the keyframe is on a Photon form and of the expected storage type, and decline otherwise. The seed (`photon_seed`, a long) needs the long editor that CML has since beta 16 (`UILongKeyframeFactory`); on older hosts that track has no editor. The attachment picker lists the parts with `PhotonAttachments`, for the entity of the form editor (animation states) or of the replay picked in the film.

### Colour values

The colours of a Photon form are `ValueColor` (as in every other form) on a host whose channels can convert an integer channel into a colour one (`KeyframeChannel.convert`, CML beta 16 or later); `PhotonColors` decides it once. The stored number is the same ARGB integer either way. Films saved before have those tracks as `integer` channels: the host converts them in place when it meets one whose property is a colour (`FormProperties.getOrCreate` and when applying), keeping the interpolation, handles and curves, and saves them as `color` from then on. A host without the conversion (BBS 2.5, FS, CML 3.0 beta 15 or older) keeps `ValueInt`, so nothing that was saved there changes, and the editor by name above is what gives those tracks a picker.
