package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.level.Level;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Queue;

import com.lowdragmc.lowdraglib2.client.scene.ParticleManager;
import com.lowdragmc.lowdraglib2.utils.virtuallevel.DummyWorld;
import com.lowdragmc.photon.client.FXSceneOptions;
import com.lowdragmc.photon.client.PhotonParticleManager;
import com.lowdragmc.photon.client.fx.FXRuntime;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.core.mixins.accessor.ParticleEngineAccessor;

/**
 * Where the emitters of an effect live (26.1): the particle engine of the game, or the one that the particle manager of the
 * editor scene keeps inside.
 *
 * <p>An engine takes a new particle into a waiting queue and makes it active at its next tick, up to 50 ms later, and an emitter is
 * a particle. A runtime that is started again to seek back is therefore not drawn until then, which showed as the effect
 * disappearing for a few frames each time the playhead went back. {@link #flush} does the move that the tick would do, for the
 * emitters of that runtime. The queue and the factory of the groups are private, so they are reached by reflection; if that fails
 * the effect behaves as before.</p>
 */
final class NativeParticleHosts
{
    private static Field pendingField;
    private static Method groupFactory;
    private static Field sceneEngineField;
    private static boolean resolved;

    private NativeParticleHosts()
    {}

    static PhotonParticleManager createManager(FXSceneOptions options)
    {
        return new PhotonParticleManager(options);
    }

    /** Makes the emitters of the runtime, just emitted, active at once instead of at the next tick of their engine. */
    static void flush(Level level, FXRuntime runtime)
    {
        if (runtime == null)
        {
            return;
        }

        resolve();

        ParticleEngine engine = level instanceof DummyWorld world ? sceneEngine(world.getParticleManager()) : Minecraft.getInstance().particleEngine;

        if (engine instanceof ParticleEngineAccessor accessor && pendingField != null && groupFactory != null)
        {
            move(engine, accessor, runtime);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void move(ParticleEngine engine, ParticleEngineAccessor accessor, FXRuntime runtime)
    {
        try
        {
            Queue<Particle> pending = (Queue<Particle>) pendingField.get(engine);
            Map<ParticleRenderType, ParticleGroup<?>> groups = accessor.getParticles();

            for (IFXObject object : runtime.objects.values())
            {
                /* Only what this runtime just emitted; a queued particle of anything else waits for its tick as always */
                if (object instanceof Particle particle && pending.remove(particle))
                {
                    ParticleGroup group = groups.computeIfAbsent(particle.getGroup(), type -> create(engine, type));

                    group.add(particle);
                }
            }
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            /* The waiting queue could not be read: the particles are made active by the tick, as before */
        }
    }

    private static ParticleGroup<?> create(ParticleEngine engine, ParticleRenderType type)
    {
        try
        {
            return (ParticleGroup<?>) groupFactory.invoke(engine, type);
        }
        catch (ReflectiveOperationException e)
        {
            throw new IllegalStateException(e);
        }
    }

    /** The engine inside the manager of the scene, which it makes when it first needs it. */
    private static ParticleEngine sceneEngine(ParticleManager manager)
    {
        try
        {
            return sceneEngineField == null || manager == null ? null : (ParticleEngine) sceneEngineField.get(manager);
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            return null;
        }
    }

    private static synchronized void resolve()
    {
        if (resolved)
        {
            return;
        }

        resolved = true;

        try
        {
            pendingField = ParticleEngine.class.getDeclaredField("particlesToAdd");
            pendingField.setAccessible(true);
            groupFactory = ParticleEngine.class.getDeclaredMethod("createParticleGroup", ParticleRenderType.class);
            groupFactory.setAccessible(true);
            sceneEngineField = ParticleManager.class.getDeclaredField("engine");
            sceneEngineField.setAccessible(true);
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            pendingField = null;
            groupFactory = null;
        }
    }
}
