package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.systems.RenderSystem;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;

import java.lang.reflect.Field;

import com.lowdragmc.lowdraglib2.client.scene.SceneCamera;
import com.lowdragmc.lowdraglib2.client.scene.SceneCameraContext;
import com.lowdragmc.lowdraglib2.client.scene.WorldSceneRenderer;
import com.lowdragmc.photon.client.PhotonParticleManager;

/**
 * Draws the editor scene on 26.1. Its particle manager does not draw through a pose stack: it extracts its particles into a render
 * state and submits them to a {@code SubmitNodeStorage}, which a {@code FeatureRenderDispatcher} then renders. The steps are
 * the ones of LDLib's {@code WorldSceneRenderer} for the particles of a scene, with the camera of the editor viewport, and
 * go into the pass that is being drawn (the projection is the one the viewport set).
 */
final class NativeEditorSceneRenderer
{
    private final SceneCamera camera = new SceneCamera();

    private RenderBuffers buffers;
    private SubmitNodeStorage storage;
    private OutlineBufferSource outline;
    private FeatureRenderDispatcher dispatcher;
    private Frustum noCull;
    private boolean noCullResolved;

    static void dropLeftovers()
    {}

    /** On 26.1 the manager takes a client level, which the private world is not: it keeps the one of the game. */
    static void attach(PhotonParticleManager manager, Level level)
    {
        manager.setLevel(Minecraft.getInstance().level);
    }

    void render(PhotonParticleManager manager, PhotonEditorView editor)
    {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Frustum frustum = this.frustum();

        if (level == null || frustum == null)
        {
            return;
        }

        FeatureRenderDispatcher dispatcher = this.dispatcher(minecraft);
        Vec3 eye = new Vec3(editor.x(), editor.y(), editor.z());
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Matrix4f viewRotation = new Matrix4f(editor.view());
        Matrix4fStack modelView = RenderSystem.getModelViewStack();

        this.camera.setLevel(level);
        this.camera.setSceneEye(eye);
        /* The editor keeps its yaw half a turn ahead of the vanilla one */
        this.camera.setSceneRotation((float) Math.toDegrees(editor.yaw()) - 180F, (float) Math.toDegrees(editor.pitch()));

        CameraRenderState state = new CameraRenderState();

        state.pos = eye;
        state.blockPos = BlockPos.containing(eye);
        state.orientation = new Quaternionf(this.camera.rotation());
        state.viewRotationMatrix = viewRotation;
        state.projectionMatrix = new Matrix4f(editor.projection());

        SceneCameraContext.set(viewRotation, editor.projection());
        modelView.pushMatrix().identity().mul(viewRotation);

        try
        {
            manager.render(this.storage, state, this.camera, frustum, partial);
            dispatcher.renderSolidFeatures();
            this.buffers.bufferSource().endBatch();
            dispatcher.renderTranslucentFeatures();
            this.buffers.bufferSource().endBatch();
            dispatcher.renderTranslucentParticles();
            this.buffers.bufferSource().endBatch();
        }
        finally
        {
            dispatcher.clearSubmitNodes();
            manager.afterRender();
            modelView.popMatrix();
            SceneCameraContext.clear();
        }
    }

    /** The dispatcher is made for a set of render buffers, as in LDLib's renderer, and made again if the game replaces them. */
    private FeatureRenderDispatcher dispatcher(Minecraft minecraft)
    {
        RenderBuffers current = minecraft.renderBuffers();

        if (this.dispatcher == null || this.buffers != current)
        {
            if (this.dispatcher != null)
            {
                this.dispatcher.close();
            }

            this.buffers = current;
            this.storage = new SubmitNodeStorage();
            this.outline = new OutlineBufferSource();
            this.dispatcher = new FeatureRenderDispatcher(this.storage, minecraft.getModelManager(), current.bufferSource(),
                minecraft.getAtlasManager(), this.outline, current.crumblingBufferSource(), minecraft.font,
                minecraft.gameRenderer.getGameRenderState());
        }

        return this.dispatcher;
    }

    /** The frustum that LDLib draws its scenes with, which culls nothing; null if it cannot be read, and then nothing is drawn. */
    private Frustum frustum()
    {
        if (!this.noCullResolved)
        {
            this.noCullResolved = true;

            try
            {
                Field field = WorldSceneRenderer.class.getDeclaredField("NO_CULL_FRUSTUM");

                field.setAccessible(true);
                this.noCull = (Frustum) field.get(null);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                this.noCull = null;
            }
        }

        return this.noCull;
    }
}
