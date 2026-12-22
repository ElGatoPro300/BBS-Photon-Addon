package elgatopro300.bbsphoton.compat.cml;

import mchorse.bbs_mod.api.replays.TrackPresentation;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeElement;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeGroup;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeTrackLayout;

import java.util.Comparator;
import java.util.List;

import elgatopro300.bbsphoton.forms.PhotonBinding;
import elgatopro300.bbsphoton.forms.PhotonForm;
import elgatopro300.bbsphoton.forms.PhotonMaterialEntry;

/** Presentation metadata only: stored paths, channels and host layout remain unchanged. */
public final class CmlTrackGroups
{
    private record Entry(String id, String label, String group, String groupLabel, int order) {}

    private static final String MATERIALS = "photon_materials";
    private static final String MATERIAL_GROUP = "bbs_photon:material.";
    private static final int MATERIAL_COLOR = 0x26A69A;

    private static final List<Entry> ENTRIES = List.of(
        new Entry("photon_fx", "bbs.keyframe.photon_fx", "effect", "bbs_photon.ui.panel_title", 0),
        new Entry("paused", "bbs_photon.ui.paused", "playback", "bbs_photon.runtime.playback", 1),
        new Entry("photon_film_sync", "bbs_photon.runtime.film_sync", "playback", "bbs_photon.runtime.playback", 2),
        new Entry("photon_speed_override", "bbs_photon.runtime.speed_override", "playback", "bbs_photon.runtime.playback", 3),
        new Entry("photon_speed", "bbs_photon.runtime.speed", "playback", "bbs_photon.runtime.playback", 4),
        new Entry("photon_start_offset", "bbs_photon.runtime.offset", "playback", "bbs_photon.runtime.playback", 5),
        new Entry("photon_fixed_seed", "bbs_photon.runtime.fixed_seed", "playback", "bbs_photon.runtime.playback", 6),
        new Entry("photon_seed", "bbs_photon.runtime.seed", "playback", "bbs_photon.runtime.playback", 7),
        new Entry("photon_signals", "bbs_photon.runtime.signals", "playback", "bbs_photon.runtime.playback", 8),
        new Entry("photon_post_enabled", "bbs_photon.runtime.enabled", "post", "bbs_photon.runtime.post", 9),
        new Entry("photon_post_effect", "bbs_photon.runtime.effect", "post", "bbs_photon.runtime.post", 10),
        new Entry("photon_post_weight", "bbs_photon.runtime.weight", "post", "bbs_photon.runtime.post", 11),
        new Entry("photon_parameters", "bbs_photon.runtime.value", "parameters", "bbs_photon.runtime.parameters", 12),
        new Entry("photon_anchors", "bbs_photon.runtime.value", "anchors", "bbs_photon.runtime.anchors", 13),
        new Entry("photon_post_parameters", "bbs_photon.runtime.value", "post", "bbs_photon.runtime.post", 14));

    public static TrackPresentation presentation(UIKeyframeSheet sheet)
    {
        if (sheet.property == null || !(FormUtils.getForm(sheet.property) instanceof PhotonForm))
        {
            return null;
        }
        String[] parts = sheet.id.replaceFirst("^(?:[0-9]+/)+", "").split("/");
        if (MATERIALS.equals(parts[0]))
        {
            return materialPresentation(sheet, parts);
        }
        Entry entry = ENTRIES.stream().filter(candidate -> candidate.id().equals(parts[0])).findFirst().orElse(null);
        if (entry == null)
        {
            return null;
        }
        String label = entry.label();

        if (parts.length > 1)
        {
            String field = parts[parts.length - 1];
            label = switch (field)
            {
                case "enabled", "property", "attachment", "x", "y", "z", "w" -> "bbs_photon.runtime." + field;
                case "target" -> "bbs_photon.runtime.object";
                case "integer" -> "bbs.ui.forms.editors.modifiers.variables.type_int";
                case "color" -> "bbs.ui.forms.editors.modifiers.variables.type_color";
                case "flag" -> "bbs.ui.forms.editors.modifiers.variables.type_bool";
                case "kind" -> "bbs.ui.add.type";
                case "offset" -> "bbs.ui.camera.panels.offset";
                default -> "bbs_photon.runtime.value";
            };

            if ("x".equals(field) && sheet.property.getParent() instanceof PhotonBinding binding && !binding.hasTrack("y"))
            {
                label = "bbs_photon.runtime.value";
            }
        }

        int color = switch (entry.group())
        {
            case "playback" -> 0x66BB6A;
            case "parameters" -> 0x42A5F5;
            case "anchors" -> 0xFFB74D;
            case "post" -> 0xAB47BC;
            default -> 0xFF00B2;
        };
        return new TrackPresentation(sheet.id, label, color,
            "bbs_photon:" + entry.group(), entry.groupLabel(), "", entry.order());
    }

    public static void finish(List<UIKeyframeElement> elements)
    {
        for (UIKeyframeElement element : elements)
        {
            if (element instanceof UIKeyframeGroup group)
            {
                finish(group.children);
                materialGroupTitle(group);
                if (!group.children.isEmpty() && group.children.stream().allMatch(child ->
                    child instanceof UIKeyframeSheet sheet && presentation(sheet) != null))
                {
                    /* Stable ordering retains the host's order within repeated list entries. */
                    group.children.sort(Comparator.comparingInt(child -> presentation((UIKeyframeSheet) child).order()));
                }
            }
            else if (element instanceof UIKeyframeSheet sheet && presentation(sheet) != null)
            {
                String[] parts = sheet.id.replaceFirst("^(?:[0-9]+/)+", "").split("/");
                PhotonMaterialEntry material = MATERIALS.equals(parts[0]) ? materialEntry(sheet) : null;
                if (material != null)
                {
                    TrackPresentation metadata = presentation(sheet);
                    String variable = material.variable.get();
                    sheet.title = () -> variable + " \u00b7 " + L10n.lang(metadata.labelKey()).get();
                }
                else if (parts.length > 2)
                {
                    TrackPresentation metadata = presentation(sheet);
                    sheet.title = () -> parts[1] + " \u00b7 " + L10n.lang(metadata.labelKey()).get();
                }
            }
        }
    }

    /**
     * Material tracks: one flat group per material slot (the host has one level of groups), ordered by
     * entry, then by the entry's enable flag and its components in track order.
     */
    private static TrackPresentation materialPresentation(UIKeyframeSheet sheet, String[] parts)
    {
        PhotonMaterialEntry entry = materialEntry(sheet);
        if (entry == null || parts.length < 3)
        {
            return null;
        }
        String field = parts[parts.length - 1];
        int index = parseIndex(parts[1]);
        int component = entry.getKind() == null ? 0 : entry.getKind().components.indexOf(field) + 1;
        String label = switch (field)
        {
            case "enabled", "x", "y", "z", "w" -> "bbs_photon.runtime." + field;
            case "color" -> "bbs.ui.forms.editors.modifiers.variables.type_color";
            case "intensity", "texture" -> "bbs_photon.materials." + field;
            default -> "bbs_photon.runtime.value";
        };
        if ("x".equals(field) && entry.getComponents().size() == 1)
        {
            label = "bbs_photon.runtime.value";
        }
        String group = MATERIAL_GROUP + sanitize(entry.target.get()) + "." + entry.slot.get();
        return new TrackPresentation(sheet.id, label, MATERIAL_COLOR, group, "bbs_photon.materials.title", "",
            100 + index * 8 + component);
    }

    /** Title a material group after its slot: "object › material n · label" (names are user data). */
    private static void materialGroupTitle(UIKeyframeGroup group)
    {
        if (!(group instanceof UIKeyframeTrackLayout.TrackGroup track) || !track.id.contains(":" + MATERIAL_GROUP))
        {
            return;
        }
        for (UIKeyframeElement child : group.children)
        {
            PhotonMaterialEntry entry = child instanceof UIKeyframeSheet sheet ? materialEntry(sheet) : null;
            if (entry != null)
            {
                group.title = L10n.lang("bbs_photon.materials.slot").format(entry.objectName.get(),
                    entry.slot.get() + 1, entry.materialLabel.get());
                return;
            }
        }
    }

    /** The material entry a track belongs to, found through the Value's parents. */
    private static PhotonMaterialEntry materialEntry(UIKeyframeSheet sheet)
    {
        BaseValue value = sheet.property;
        while (value != null)
        {
            if (value instanceof PhotonMaterialEntry entry)
            {
                return entry;
            }
            value = value.getParent();
        }
        return null;
    }

    private static int parseIndex(String text)
    {
        try
        {
            return Math.max(0, Integer.parseInt(text));
        }
        catch (NumberFormatException e)
        {
            return 0;
        }
    }

    /** Group ids accept only lowercase letters, digits, dots, dashes and underscores. */
    private static String sanitize(String text)
    {
        return text.toLowerCase().replaceAll("[^a-z0-9_.-]", "_");
    }
}
