package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;

import com.lowdragmc.photon.client.PhotonParticleManager;
import com.lowdragmc.photon.client.postfx.runtime.PostEffectStack;

/**
 * Draws the editor scene (1.21.1 signature of Photon's particle manager) in the pass of the viewport that is
 * being drawn: the projection is the one of the viewport, the model view is its view rotation, and the camera
 * of the manager is the one of the editor, so the billboards face the viewer of the editor.
 */
final class NativeEditorSceneRenderer
{
    private final EditorCamera camera = new EditorCamera();

    /**
     * Photon's scene stack is consumed by its own scene view; here whatever was left in it is dropped, so that it cannot
     * pile up frame after frame.
     */
    static void dropLeftovers()
    {
        if (PostEffectStack.EDITOR_SCENE.hasPending())
        {
            PostEffectStack.EDITOR_SCENE.onFrameEnd();
        }
    }

    /** Gives the manager the level its particles belong to. */
    static void attach(PhotonParticleManager manager, Level level)
    {
        manager.setLevel(level);
    }

    void render(PhotonParticleManager manager, PhotonEditorView editor)
    {
        Matrix4f view = editor.view();
        double x = editor.x();
        double y = editor.y();
        double z = editor.z();

        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        Entity entity = minecraft.getCameraEntity();

        if (level == null || entity == null)
        {
            return;
        }

        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        float[] color = RenderSystem.getShaderColor().clone();
        NativePostPreview.PreviewState state = NativePostPreview.PreviewState.capture();

        float partialTick = minecraft.getTimer().getGameTimeDeltaPartialTick(false);

        this.camera.prepare(level, entity, view, x, y, z, partialTick);

        modelView.pushMatrix().identity().mul(view);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        minecraft.gameRenderer.lightTexture().turnOnLightLayer();

        try
        {
            manager.render(new PoseStack(), this.camera, partialTick, type -> true);
        }
        finally
        {
            /* Photon raises this while it draws a scene; if the draw failed half way it would stay up and send the
             * post effects of the whole game to the scene stack */
            PostEffectStack.setEditorSceneRendering(false);
            minecraft.gameRenderer.lightTexture().turnOffLightLayer();
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
            state.restore();
        }
    }

    /** A camera that stands where the camera of the editor stands and looks where it looks. */
    private static final class EditorCamera extends Camera
    {
        private void prepare(Level level, Entity entity, Matrix4f view, double x, double y, double z, float partialTick)
        {
            /* Sets the level and the entity that the camera keeps; the pose is then replaced */
            this.setup(level, entity, false, false, partialTick);
            this.setPosition(x, y, z);

            Quaternionf rotation = this.rotation();

            view.getNormalizedRotation(rotation).conjugate();
            this.getLookVector().set(0F, 0F, -1F).rotate(rotation);
            this.getUpVector().set(0F, 1F, 0F).rotate(rotation);
            this.getLeftVector().set(-1F, 0F, 0F).rotate(rotation);
        }
    }
}
