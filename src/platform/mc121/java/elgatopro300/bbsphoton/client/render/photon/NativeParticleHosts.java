package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.world.level.Level;

import com.google.common.collect.EvictingQueue;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Queue;

import com.lowdragmc.lowdraglib2.utils.virtuallevel.DummyWorld;
import com.lowdragmc.photon.client.FXSceneOptions;
import com.lowdragmc.photon.client.PhotonParticleManager;
import com.lowdragmc.photon.client.fx.FXRuntime;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.core.mixins.accessor.ParticleEngineAccessor;

/**
 * Where the emitters of an effect live (1.21.1): the particle manager of the editor scene or the particle engine of the game.
 *
 * <p>Both take a new particle into a waiting queue and make it active at their next tick, up to 50 ms later, and an emitter is a
 * particle. A runtime that is started again to seek back is therefore not drawn until then, which showed as the effect
 * disappearing for a few frames each time the playhead went back. Photon's own timeline does not see it because it ticks its
 * manager while it simulates. {@link #flush} does the move that the tick would do, for the emitters of that runtime.</p>
 */
final class NativeParticleHosts
{
    private static Field pendingField;
    private static boolean resolved;

    private NativeParticleHosts()
    {}

    static PhotonParticleManager createManager(FXSceneOptions options)
    {
        return new EditorManager(options);
    }

    /** Makes the emitters of the runtime, just emitted, active at once instead of at the next tick of their host. */
    static void flush(Level level, FXRuntime runtime)
    {
        if (runtime == null)
        {
            return;
        }

        if (level instanceof DummyWorld world)
        {
            if (world.getParticleManager() instanceof EditorManager manager)
            {
                manager.flushPending();
            }

            return;
        }

        flushEngine(runtime);
    }

    @SuppressWarnings("unchecked")
    private static void flushEngine(FXRuntime runtime)
    {
        ParticleEngine engine = Minecraft.getInstance().particleEngine;

        if (!(engine instanceof ParticleEngineAccessor accessor))
        {
            return;
        }

        Queue<Particle> pending = pending(engine);

        if (pending == null)
        {
            return;
        }

        for (IFXObject object : runtime.objects.values())
        {
            /* Only what this runtime just emitted; a queued particle of anything else waits for its tick as always */
            if (object instanceof Particle particle && pending.remove(particle))
            {
                accessor.getParticles().computeIfAbsent(particle.getRenderType(), type -> EvictingQueue.create(16384)).add(particle);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static synchronized Queue<Particle> pending(ParticleEngine engine)
    {
        if (!resolved)
        {
            resolved = true;

            try
            {
                pendingField = ParticleEngine.class.getDeclaredField("particlesToAdd");
                pendingField.setAccessible(true);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                pendingField = null;
            }
        }

        try
        {
            return pendingField == null ? null : (Queue<Particle>) pendingField.get(engine);
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            return null;
        }
    }

    /** The manager of the scene, which can make what is waiting to be added active without ticking. */
    static final class EditorManager extends PhotonParticleManager
    {
        EditorManager(FXSceneOptions options)
        {
            super(options);
        }

        void flushPending()
        {
            for (Particle particle : this.waitToAdded)
            {
                this.particles.computeIfAbsent(particle.getRenderType(), type -> new ArrayDeque<>()).add(particle);
            }

            this.waitToAdded.clear();
        }
    }
}
