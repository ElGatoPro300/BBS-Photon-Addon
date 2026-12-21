package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.forms.renderers.FormRenderType;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.dashboard.UIDashboard;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.model_blocks.UIModelBlockPanel;

import org.joml.Matrix4f;

/** Host adapter for sampled time, viewport mode and entity placement. */
public final class HostRenderAccess
{
    public static boolean exterior()
    {
        return UIModelBlockPanel.toggleRendering;
    }

    /**
     * Whether the effect of this draw runs in the private editor scene. The viewport of the film form editor is
     * painted over the world behind an opaque background, so a world effect is never seen there; the immersive
     * palette of the model block shows the world, where the effect is drawn as always.
     */
    public static boolean editorScene(FormRenderingContext context)
    {
        if (!context.modelRenderer || context.type != FormRenderType.PREVIEW)
        {
            return false;
        }

        Object menu = BbsRenderBridge.currentMenu();

        if (menu instanceof UIDashboard dashboard)
        {
            for (UIFormPalette palette : dashboard.getRoot().getChildren(UIFormPalette.class))
            {
                if (palette.isImmersive())
                {
                    return false;
                }
            }
        }

        return true;
    }

    public static Matrix4f world(FormRenderingContext context)
    {
        return BaseFilmController.getMatrixForRenderWithRotation(context.entity, 0D, 0D, 0D, context.getTransition());
    }

    public static float preview(FormRenderingContext context)
    {
        return context.previewTick;
    }

    public static float animation(FormRenderingContext context)
    {
        return context.animationTick;
    }
}
