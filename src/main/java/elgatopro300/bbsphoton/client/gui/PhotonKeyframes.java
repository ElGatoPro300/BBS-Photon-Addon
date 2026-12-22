package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.utils.keyframes.Keyframe;

import elgatopro300.bbsphoton.forms.PhotonForm;
import elgatopro300.bbsphoton.forms.PhotonMaterialEntry;

/**
 * Which keyframes belong to a Photon form. Some editors are picked by the name of the track, and names like {@code color} or
 * {@code texture} are shared with the tracks of other forms, so an editor of the addon has to decline what is not its own.
 */
final class PhotonKeyframes
{
    private PhotonKeyframes()
    {}

    /** The track the keyframe is on, if it is one of a Photon form. */
    static UIKeyframeSheet sheet(Keyframe<?> keyframe, UIKeyframes editor)
    {
        if (editor == null || editor.getGraph() == null)
        {
            return null;
        }

        UIKeyframeSheet sheet = editor.getGraph().getSheet(keyframe);

        return sheet == null || form(sheet) == null ? null : sheet;
    }

    /** The Photon form the track is of. */
    static PhotonForm form(UIKeyframeSheet sheet)
    {
        for (BaseValue value = sheet.property; value != null; value = value.getParent())
        {
            if (value instanceof PhotonForm form)
            {
                return form;
            }
        }

        return null;
    }

    /** The material entry the track belongs to, or {@code null} when it is not a material track. */
    static PhotonMaterialEntry material(UIKeyframeSheet sheet)
    {
        for (BaseValue value = sheet.property; value != null; value = value.getParent())
        {
            if (value instanceof PhotonMaterialEntry entry)
            {
                return entry;
            }
        }

        return null;
    }
}
