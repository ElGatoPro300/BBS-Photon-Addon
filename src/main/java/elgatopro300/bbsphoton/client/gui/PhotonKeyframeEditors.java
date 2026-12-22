package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.api.client.events.RegisterKeyframeEditorsEvent;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.utils.keyframes.factories.KeyframeFactories;

import com.lowdragmc.photon.client.postfx.PhotonPostFX;
import elgatopro300.bbsphoton.client.render.photon.PhotonTextureCatalog;
import elgatopro300.bbsphoton.forms.PhotonAnchor;
import elgatopro300.bbsphoton.forms.PhotonMaterialEntry;

/**
 * The keyframe editors of the tracks of a Photon form. A track gets the editor of what it holds, not the one of how it is
 * stored: the colours are integers, and the effect, the post effect and the textures are text that is chosen from a list.
 * Editors picked by the name of the track decline what is not a track of a Photon form (the names are shared with other forms).
 */
public final class PhotonKeyframeEditors
{
    private PhotonKeyframeEditors()
    {}

    public static void register(RegisterKeyframeEditorsEvent event)
    {
        event.<Integer>registerProperty("color", (keyframe, editor) ->
            PhotonKeyframes.sheet(keyframe, editor) != null && keyframe.getFactory() == KeyframeFactories.INTEGER
                ? new UIPhotonColorKeyframeFactory(keyframe, editor) : null);
        event.<String>registerProperty("photon_post_effect", (keyframe, editor) -> new UIPhotonPickerKeyframeFactory(keyframe, editor,
            L10n.lang("bbs_photon.runtime.pick_effect"), L10n.lang("bbs_photon.runtime.effect"),
            () -> PhotonPostFX.listEffectPaths().stream().map(path -> path.replace(" (fullscreen)", "")).toList()));
        event.<String>registerProperty("attachment", (keyframe, editor) ->
        {
            UIKeyframeSheet sheet = PhotonKeyframes.sheet(keyframe, editor);

            if (sheet == null || !(sheet.property.getParent() instanceof PhotonAnchor) || keyframe.getFactory() != KeyframeFactories.STRING)
            {
                return null;
            }

            return new UIPhotonPickerKeyframeFactory(keyframe, editor, L10n.lang("bbs_photon.runtime.pick_attachment"),
                L10n.lang("bbs_photon.runtime.attachment"), () -> PhotonAttachments.list(PhotonKeyframes.form(sheet), editor));
        });
        event.<String>registerProperty("texture", (keyframe, editor) ->
        {
            UIKeyframeSheet sheet = PhotonKeyframes.sheet(keyframe, editor);
            PhotonMaterialEntry material = sheet == null ? null : PhotonKeyframes.material(sheet);

            /* A sprite names a sprite of an atlas, not a texture file, so it keeps the text box only */
            if (material == null || keyframe.getFactory() != KeyframeFactories.STRING || "sprite".equals(material.materialType.get()))
            {
                return null;
            }

            return new UIPhotonPickerKeyframeFactory(keyframe, editor, L10n.lang("bbs_photon.materials.pick_texture"),
                L10n.lang("bbs_photon.materials.textures"), PhotonTextureCatalog::list);
        });
    }
}
