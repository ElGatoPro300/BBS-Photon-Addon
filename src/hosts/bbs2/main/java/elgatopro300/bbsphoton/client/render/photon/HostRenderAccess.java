package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.dashboard.UIDashboard;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.model_blocks.UIModelBlockPanel;
import mchorse.bbs_mod.utils.MathUtils;
import mchorse.bbs_mod.utils.interps.Lerps;

import org.joml.Matrix4f;

/** Host adapter for sampled time, viewport mode and entity placement. */
public final class HostRenderAccess
{
    /** Whether the form is drawn to cast a shadow (of a shader pack), so its stack looks from the light and not from the camera. */
    public static boolean shadowPass()
    {
        return BBSRendering.isIrisShadowPass();
    }

    public static boolean exterior()
    {
        Object menu = BbsRenderBridge.currentMenu();
        return menu instanceof UIDashboard dashboard
            && dashboard.getPanels().panel instanceof UIModelBlockPanel panel && UIModelBlockPanel.toggleRendering;
    }

    /** The private editor scene is only used on the CML host. */
    public static boolean editorScene(FormRenderingContext context)
    {
        return false;
    }

    /** This host has no preview clock in its form editor, so the addon keeps its own one. */
    public static boolean addonPreviewClock()
    {
        return true;
    }

    public static boolean editorClock(FormRenderingContext context)
    {
        return false;
    }

    public static BbsRenderBridge.FxTransform editorSceneTransform(FormRenderingContext context)
    {
        return null;
    }

    public static void drawEditorScene(FormRenderingContext context, PhotonEditorScene scene)
    {}

    public static Matrix4f world(FormRenderingContext context)
    {
        IEntity entity = context.entity;
        float transition = context.getTransition();
        double x = Lerps.lerp(entity.getPrevX(), entity.getX(), transition);
        double y = Lerps.lerp(entity.getPrevY(), entity.getY(), transition);
        double z = Lerps.lerp(entity.getPrevZ(), entity.getZ(), transition);
        return new Matrix4f().translation((float) x, (float) y, (float) z)
            .rotateY(MathUtils.toRad(-entity.getRenderBodyYaw(transition)));
    }

    public static float preview(FormRenderingContext context)
    {
        return context.modelRenderer && context.entity != null
            ? context.entity.getAge() + context.getTransition() : Float.NaN;
    }

    public static float animation(FormRenderingContext context)
    {
        Object menu = BbsRenderBridge.currentMenu();
        if (menu instanceof UIDashboard dashboard && dashboard.getPanels().panel instanceof UIFilmPanel panel)
        {
            float tick = replayTick(panel.getController().editorController, context);
            if (Float.isFinite(tick))
            {
                return tick;
            }
        }
        for (BaseFilmController controller : BBSModClient.getFilms().getControllers())
        {
            float tick = replayTick(controller, context);
            if (Float.isFinite(tick))
            {
                return tick;
            }
        }
        return context.entity == null ? Float.NaN : context.entity.getAge() + context.getTransition();
    }

    private static float replayTick(BaseFilmController controller, FormRenderingContext context)
    {
        if (controller != null && controller.film != null && context.entity != null)
        {
            for (int i = 0; i < controller.film.replays.getList().size(); i++)
            {
                Replay replay = controller.film.replays.getList().get(i);
                if (controller.getEntities().get(i) == context.entity)
                {
                    return replay.getTick(controller.getTick()) + (controller.paused ? 0F : context.getTransition());
                }
            }
        }
        return Float.NaN;
    }
}
