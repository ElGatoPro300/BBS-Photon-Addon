package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.camera.Camera;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.forms.renderers.FormRenderType;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.dashboard.UIDashboard;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.model_blocks.UIModelBlockPanel;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

/** Host adapter for sampled time, viewport mode and entity placement. */
public final class HostRenderAccess
{
    /** Whether the form is drawn to cast a shadow (of a shader pack or of another mod), so its stack looks from the light and not from the camera. */
    public static boolean shadowPass()
    {
        return BBSRendering.isIrisShadowPass() || BBSRendering.isExternalShadowPass();
    }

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

    /**
     * Whether this draw is a preview of the form editor whose tick is the preview clock of the editor (the clock a Photon form
     * plays on), so the effect is a function of that clock: it stops when the clock stops, restarts when it goes back and
     * catches up when it jumps ahead, as it does with the film clock.
     */
    /** Whether this host has no preview clock in its form editor, so that the addon keeps its own one. */
    public static boolean addonPreviewClock()
    {
        return false;
    }

    public static boolean editorClock(FormRenderingContext context)
    {
        return context.modelRenderer && Float.isFinite(context.previewTick);
    }

    /**
     * The pose of the effect in the space of the editor scene, which is the one the editor camera looks at: the stack of the
     * draw is the view of the camera, its position and then the transforms of the form, so the transforms are what is left
     * after taking the view out and putting the position back. {@code null} when the draw has no stack.
     */
    public static BbsRenderBridge.FxTransform editorSceneTransform(FormRenderingContext context)
    {
        PoseStack stack = NativeBbsAccess.stack(context);

        if (stack == null)
        {
            return null;
        }

        Camera camera = context.camera;
        Matrix4f world = new Matrix4f().translation((float) camera.position.x, (float) camera.position.y, (float) camera.position.z)
            .mul(new Matrix4f(camera.view).invert())
            .mul(stack.last().pose());
        Vector3f position = world.getTranslation(new Vector3f());
        Quaternionf rotation = world.getUnnormalizedRotation(new Quaternionf());

        return new BbsRenderBridge.FxTransform(position, rotation, world.getScale(new Vector3f()));
    }

    /** Draws the editor scene in the viewport that is being drawn, seen from the camera of the editor. */
    public static void drawEditorScene(FormRenderingContext context, PhotonEditorScene scene)
    {
        Camera camera = context.camera;

        scene.render(new PhotonEditorView(new Matrix4f(camera.view), new Matrix4f(camera.projection), camera.position.x, camera.position.y,
            camera.position.z, camera.rotation.x, camera.rotation.y));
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
