package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.renderers.FormRenderType;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.dashboard.UIDashboard;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.forms.editors.UIFormEditor;

import elgatopro300.bbsphoton.forms.PhotonForm;

/**
 * Finds the form editor behind a draw in the world. With the world rendering of the model block editor (F7) the form is not drawn in the
 * viewport but by its block, and that draw knows nothing about the editor, although the block holds the very form that is being edited.
 */
public final class WorldFormEditor
{
    private WorldFormEditor()
    {}

    /** The editor that has the form open while its block draws it, or {@code null} for any other draw. */
    public static UIFormEditor find(PhotonForm form, FormRenderingContext context)
    {
        if (context.modelRenderer || context.type != FormRenderType.MODEL_BLOCK || !HostRenderAccess.exterior()
            || !(BbsRenderBridge.currentMenu() instanceof UIDashboard dashboard))
        {
            return null;
        }

        for (UIFormPalette palette : dashboard.getRoot().getChildren(UIFormPalette.class))
        {
            if (palette.editor.form != null && palette.editor.form == FormUtils.getRoot(form))
            {
                return palette.editor;
            }
        }

        return null;
    }
}
