package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.world.level.Level;

import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lowdragmc.lowdraglib2.utils.virtuallevel.DummyWorld;
import com.lowdragmc.photon.client.FXSceneOptions;
import com.lowdragmc.photon.client.PhotonParticleManager;
import com.lowdragmc.photon.client.postfx.runtime.PostFXTargetPool;

/**
 * A private world with its own Photon particle manager, where the effects of the form editor preview run.
 *
 * <p>Photon registers an effect in the particle manager of the level of its executor: a {@link DummyWorld}
 * with a {@link PhotonParticleManager} keeps the particles out of the game world, so they can be drawn in
 * the pass of the editor viewport with the camera of the editor, instead of behind the UI in the world pass.
 * One scene is shared by every preview: it is created when the first preview takes it, emptied when the last one
 * lets it go and dropped when the client leaves the world.</p>
 */
public final class PhotonEditorScene
{
    private static final Logger LOGGER = LoggerFactory.getLogger("BBSPhoton/scene");

    private static PhotonEditorScene instance;
    private static boolean failed;

    private final DummyWorld level;
    private final PhotonParticleManager manager;
    private final NativeEditorSceneRenderer renderer = new NativeEditorSceneRenderer();
    private int users;
    private long lastDrawnFrame = -1L;
    private boolean broken;

    private PhotonEditorScene()
    {
        this.level = new DummyWorld();
        this.manager = NativeParticleHosts.createManager(FXSceneOptions.DEFAULT);

        NativeEditorSceneRenderer.attach(this.manager, this.level);
        this.level.setParticleManager(this.manager);
        this.manager.play();
    }

    /** @return the shared scene, now held by the caller, or {@code null} when it cannot be made on this setup */
    public static synchronized PhotonEditorScene acquire()
    {
        if (failed)
        {
            return null;
        }

        if (instance == null)
        {
            try
            {
                instance = new PhotonEditorScene();
            }
            catch (RuntimeException | LinkageError e)
            {
                /* Not retried every frame: the previews fall back to the world pass */
                failed = true;
                LOGGER.warn("The editor scene could not be created, effects stay in the world pass: {}", e.toString());

                return null;
            }
        }

        instance.users++;

        return instance;
    }

    public synchronized void release()
    {
        this.users = Math.max(0, this.users - 1);

        /* The world and the manager stay for the next preview (a restart lets go and takes it again); only the
         * particles go. Leaving the world drops the scene (dispose) */
        if (this.users == 0)
        {
            this.manager.clear();
        }
    }

    /** Advances the particles of the scene by one client tick; does nothing while no preview holds it. */
    public static synchronized void tickAll()
    {
        if (instance != null)
        {
            instance.manager.tick();
        }
    }

    /** Drops the scene whatever its users, as when the client leaves the world. */
    public static synchronized void dispose()
    {
        if (instance != null)
        {
            instance.manager.clear();
            instance = null;
        }
    }

    /**
     * Draws the particles of the scene in the pass that is being drawn, seen from the camera of the editor.
     * Once per frame, whichever preview asks first, since the manager is shared.
     *
     * @param view the rotation of the camera of the editor, without its position
     */
    public void render(Matrix4f view, double x, double y, double z)
    {
        long frame = PostFXTargetPool.currentFrame();

        if (this.broken || frame == this.lastDrawnFrame)
        {
            return;
        }

        this.lastDrawnFrame = frame;

        try
        {
            this.renderer.render(this.manager, view, x, y, z);
        }
        catch (RuntimeException | LinkageError e)
        {
            /* A failing draw must not take the editor with it: the scene stays silent from then on */
            this.broken = true;
            LOGGER.warn("The editor scene could not be drawn and is not drawn any more: {}", e.toString());
        }
        finally
        {
            NativeEditorSceneRenderer.dropLeftovers();
        }
    }

    public Level level()
    {
        return this.level;
    }

    public PhotonParticleManager manager()
    {
        return this.manager;
    }
}
