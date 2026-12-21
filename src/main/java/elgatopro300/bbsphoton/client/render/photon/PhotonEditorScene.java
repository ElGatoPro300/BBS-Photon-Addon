package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.world.level.Level;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lowdragmc.lowdraglib2.utils.virtuallevel.DummyWorld;
import com.lowdragmc.photon.client.FXSceneOptions;
import com.lowdragmc.photon.client.PhotonParticleManager;

/**
 * A private world with its own Photon particle manager, where the effects of the form editor preview run.
 *
 * <p>Photon registers an effect in the particle manager of the level of its executor: a {@link DummyWorld}
 * with a {@link PhotonParticleManager} keeps the particles out of the game world, so they can be drawn in
 * the pass of the editor viewport with the camera of the editor, instead of behind the UI in the world pass.
 * One scene is shared by every preview: it is created when the first preview takes it and dropped when
 * the last one lets it go.</p>
 */
public final class PhotonEditorScene
{
    private static final Logger LOGGER = LoggerFactory.getLogger("BBSPhoton/scene");

    private static PhotonEditorScene instance;
    private static boolean failed;

    private final DummyWorld level;
    private final PhotonParticleManager manager;
    private int users;

    private PhotonEditorScene()
    {
        this.level = new DummyWorld();
        this.manager = new PhotonParticleManager(FXSceneOptions.DEFAULT);

        this.manager.setLevel(this.level);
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

        if (this.users == 0)
        {
            this.manager.clear();

            if (instance == this)
            {
                instance = null;
            }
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

    public Level level()
    {
        return this.level;
    }

    public PhotonParticleManager manager()
    {
        return this.manager;
    }
}
