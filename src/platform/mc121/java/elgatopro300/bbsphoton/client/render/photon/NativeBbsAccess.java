package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

final class NativeBbsAccess
{
    private NativeBbsAccess()
    {
    }

    public static Object currentMenu()
    {
        Object screen = Minecraft.getInstance().screen;

        if (screen == null)
        {
            return null;
        }

        try
        {
            return screen.getClass().getMethod("getMenu").invoke(screen);
        }
        catch (ReflectiveOperationException e)
        {
            return null;
        }
    }

    public static Level world(IEntity entity)
    {
        if (entity != null)
        {
            try
            {
                Object world = entity.getClass().getMethod("getWorld").invoke(entity);

                if (world instanceof Level level)
                {
                    return level;
                }
            }
            catch (ReflectiveOperationException e)
            {
                /* Synthetic previews may not expose an accessible world. */
            }
        }

        return Minecraft.getInstance().level;
    }

    static PoseStack stack(FormRenderingContext context)
    {
        try
        {
            return (PoseStack) context.getClass().getField("stack").get(context);
        }
        catch (ReflectiveOperationException | ClassCastException e)
        {
            return null;
        }
    }

    /**
     * The pose of a form drawn in the world, measured from the camera along the axes of the world. The view of the camera is
     * in the model view of the game for a model block and for a film without a shader pack, but in the stack for a film with
     * one (it is drawn at the solid terrain, before the game sets its model view), so it is taken out of the product of both.
     * The view is the one of the pass and not the rotation of the camera: a shader pack adds the roll and the bobbing to it.
     */
    static Matrix4f fromCamera(PoseStack stack)
    {
        return new Matrix4f(BBSRendering.camera).invert().mul(RenderSystem.getModelViewMatrix()).mul(stack.last().pose());
    }

    static Vec3 position(Camera camera)
    {
        return camera.getPosition();
    }
}
