package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.BBSMod;
import mchorse.bbs_mod.forms.renderers.FormRenderType;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;

import net.minecraft.nbt.CompoundTag;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

import com.lowdragmc.photon.client.PhotonParticleManager;
import com.lowdragmc.photon.client.fx.FXRuntime;
import com.lowdragmc.photon.client.gameobject.FXObject;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.lowdragmc.photon.client.gameobject.particle.IParticle;
import elgatopro300.bbsphoton.client.api.PhotonSignalEvent;
import elgatopro300.bbsphoton.forms.PhotonForm;

/** Per-playback clock and control ownership. No renderer or UI owns simulation details. */
public final class PhotonRuntimeController
{
    /* The target is reached inside one frame, as Photon's own timeline does when it is scrubbed: a runtime that is still being
     * caught up shows a part of the effect, which reads as the effect blinking. The bound only keeps a jump of many minutes from
     * stalling the game; the rest is caught up in the next frames */
    private static final int MAX_STEPS_PER_FRAME = 20000;
    /* A clock that moves on by up to this many ticks in a frame is playing (a low frame rate, a speed over 1) and gives the signals it goes
     * through; a longer step is a jump, which gives none */
    private static final long MAX_PLAYED_STEPS = 10L;
    private final PausableEntityEffectExecutor executor;
    private final PhotonForm form;
    /* The effect follows the preview clock of the form editor, as it follows the film clock with film sync */
    private final boolean editorClock;
    private final PhotonRuntimeParameters parameters = new PhotonRuntimeParameters();
    private final PhotonRuntimeMaterials materials = new PhotonRuntimeMaterials();
    private final PhotonObjectAnchors anchors = new PhotonObjectAnchors();
    private final PhotonPostEffects postEffects = new PhotonPostEffects();
    private final ArrayDeque<String> signals = new ArrayDeque<>();
    private final SignalDispatch signalDispatch = new SignalDispatch();
    /* Photon gives the signals of the first tick while the effect starts, before it is known whether it starts there or is on its way to a later time */
    private final List<Runnable> startSignals = new ArrayList<>();
    private boolean starting;
    private boolean simulating;
    private boolean sampledBefore;
    private boolean initialized;
    private boolean previousSync;
    private boolean previousSeeded;
    private long previousSeed;
    private float previousOffset;
    private long simulatedTicks;
    private long targetTicks;
    /* The look of a frozen effect: the tick it was sampled at last frame, since when it has not moved, and whether the
     * particles already show their own state and not a blend of the last two ticks */
    private float previousTick = Float.NaN;
    private long stillSince;
    private boolean settled;
    private boolean seeked;

    public PhotonRuntimeController(PausableEntityEffectExecutor executor, PhotonForm form, boolean editorClock)
    {
        this.executor = executor;
        this.form = form;
        this.editorClock = editorClock;
    }

    /** How long a sampled tick has to stand still before the effect is taken as frozen and not as playing. */
    private static final long STILL_NANOS = 120_000_000L;

    /** Whether the time of the effect is given by a clock (the film or the editor one) and not by real time. */
    private boolean synced()
    {
        return this.form.filmSync.get() || this.editorClock;
    }

    public boolean useSeed()
    {
        return this.form.fixedSeed.get() || this.synced();
    }

    public long seed()
    {
        return this.form.seed.get();
    }

    public PhotonPostEffects postEffects()
    {
        return this.postEffects;
    }

    public void beforeEvaluation()
    {
        this.parameters.restore();
        this.anchors.restore();
    }

    public void afterEvaluation()
    {
        FXRuntime runtime = this.executor.getRuntime();
        if (runtime == null)
        {
            return;
        }
        this.parameters.apply(runtime, this.form.parameters.getList());
        if (this.form.speedOverride.get())
        {
            runtime.root.setSelfTimeScale(this.executor.isPaused() ? 0F : this.simulating ? 1F : this.form.speed.get());
        }
        this.anchors.apply(runtime);
    }

    public void render(FormRenderingContext context, float preview, boolean paused)
    {
        boolean sync = this.synced();
        float tick = Float.isFinite(preview) ? preview : HostRenderAccess.animation(context);
        boolean sampled = Float.isFinite(tick);
        float offset = PhotonRuntimeParameters.finite(this.form.startOffset.get());
        float speed = this.form.speedOverride.get() ? this.form.speed.get() : 1F;
        boolean changed = this.initialized && (this.previousSync != sync || this.previousSeeded != this.useSeed()
            || this.previousSeed != this.seed() || this.previousOffset != offset);
        this.postEffects.setPreview(context.ui || context.modelRenderer
            || context.type == FormRenderType.PREVIEW);
        this.anchors.sample(this.form, context);
        if (changed)
        {
            this.reset();
        }
        this.previousSync = sync;
        this.previousSeeded = this.useSeed();
        this.previousSeed = this.seed();
        this.previousOffset = offset;
        this.initialized = true;
        long target = (long) Math.floor(Math.max(0D, (sync && sampled ? tick * speed : 0D) + offset));
        boolean liveStep = this.sampledBefore && !changed && !paused && target - this.simulatedTicks == 1L;
        long steps = target - this.simulatedTicks;
        boolean played = !changed && !paused && steps > 0L && steps <= MAX_PLAYED_STEPS;
        if (!this.sampledBefore && !paused && target <= MAX_PLAYED_STEPS)
        {
            this.startSignals.forEach(Runnable::run);
        }
        this.startSignals.clear();
        if (!this.form.paused.get() || !this.sampledBefore)
        {
            this.targetTicks = target;
        }
        if (sync && sampled && this.targetTicks < this.simulatedTicks)
        {
            this.reset();
        }
        boolean catchingUp = this.simulatedTicks < this.targetTicks;
        if (catchingUp)
        {
            this.advance(liveStep, played);
        }
        FXRuntime runtime = this.executor.getRuntime();
        if (runtime == null)
        {
            return;
        }
        boolean controlled = sync && sampled;
        this.settle(runtime, controlled, tick, catchingUp && !liveStep, controlled ? this.form.paused.get() : paused);
        this.executor.setPaused(paused || controlled || this.simulatedTicks < this.targetTicks);
        if (!this.executor.isPaused())
        {
            runtime.setRate(this.form.speedOverride.get() ? speed : 1F);
        }
        this.signalDispatch.set(runtime.timelinePlayer, this.form.signals.get() && !paused && (played || !catchingUp));
        runtime.timelinePlayer.setAudioDispatch(!catchingUp && !paused && !controlled);
        this.beforeEvaluation();
        this.afterEvaluation();
        /* Materials are drawn at the film time when film sync drives the effect (frozen with it while the
         * form is paused, like the particles), else at each emitter's age */
        float materialTicks = !controlled ? Float.NaN : this.form.paused.get() ? (float) this.targetTicks : tick * speed + offset;
        this.materials.apply(runtime, this.form.materials.getList(), materialTicks);
        this.postEffects.render(this.form, runtime, context);
        this.sampledBefore = true;
    }

    /**
     * A frozen effect must show its own tick, not a blend of the last two. What is drawn depends on the part of the tick that the
     * game is at, and that part keeps changing while the clock is stopped, so the effect seemed to play between two ticks forever.
     * Photon's timeline has no such part when it is paused. Once the effect is known to be frozen (it is paused, the clock jumped,
     * or its tick has not moved for a moment) it is drawn without it ({@link FrozenEffects}), and each particle takes its present
     * state as where it was.
     */
    private void settle(FXRuntime runtime, boolean controlled, float tick, boolean jumped, boolean paused)
    {
        long now = System.nanoTime();

        if (!controlled)
        {
            this.previousTick = Float.NaN;
        }
        else if (Float.compare(tick, this.previousTick) != 0)
        {
            this.previousTick = tick;
            this.stillSince = now;
            this.settled = false;
        }

        boolean frozen = paused || controlled && (this.settled || jumped || this.seeked || now - this.stillSince >= STILL_NANOS);
        boolean settles = frozen && !this.settled;

        this.settled = frozen;
        this.executor.setFrozen(frozen);

        if (!settles)
        {
            return;
        }

        this.seeked = false;

        for (IFXObject object : runtime.objects.values())
        {
            if (object instanceof ParticleEmitter emitter)
            {
                for (Queue<IParticle> particles : emitter.getParticles().values())
                {
                    for (IParticle particle : particles)
                    {
                        particle.syncOrigin();
                    }
                }
            }
        }
    }

    private void reset()
    {
        this.seeked = true;
        FXRuntime previous = this.executor.getRuntime();
        Vector3f position = previous == null ? null : new Vector3f(previous.root.transform().position());
        Quaternionf rotation = previous == null ? null : new Quaternionf(previous.root.transform().rotation());
        Vector3f scale = previous == null ? null : new Vector3f(previous.root.transform().scale());
        this.parameters.restore();
        this.anchors.restore();
        this.materials.clear();
        this.simulatedTicks = 0L;
        this.executor.restart();
        /* Going back in time is not a new start of the effect */
        this.startSignals.clear();
        this.signalDispatch.renew();
        FXRuntime current = this.executor.getRuntime();
        /* The new emitters wait for the next tick of their host to be drawn; they are made active now, so that going back
         * in time does not leave the effect missing for the frames until then */
        NativeParticleHosts.flush(this.executor.getLevel(), current);
        if (position != null && current != null)
        {
            current.root.updatePos(position);
            current.root.updateRotation(rotation);
            current.root.updateScale(scale);
        }
    }

    private void advance(boolean live, boolean played)
    {
        FXRuntime runtime = this.executor.getRuntime();
        if (runtime == null)
        {
            return;
        }
        this.simulating = true;
        this.signalDispatch.set(runtime.timelinePlayer, played && this.form.signals.get());
        runtime.timelinePlayer.setAudioDispatch(live);
        this.executor.setPaused(false);
        runtime.setRate(1F);
        try
        {
            for (int i = 0; i < MAX_STEPS_PER_FRAME && this.simulatedTicks < this.targetTicks; i++)
            {
                /* Photon's fast simulation skips what only matters when drawn (lights, tails); the last tick, the one that is
                 * seen, is a full one */
                PhotonParticleManager.setFastSimulation(this.simulatedTicks + 1L < this.targetTicks);

                for (IFXObject object : runtime.objects.values())
                {
                    if (object instanceof FXObject fxObject)
                    {
                        fxObject.tick();
                    }
                }
                this.simulatedTicks++;
            }
        }
        finally
        {
            PhotonParticleManager.setFastSimulation(false);
            this.simulating = false;
            this.executor.setPaused(true);
        }
    }

    public void setStarting(boolean starting)
    {
        this.starting = starting;
    }

    public void signal(String channel, String name, CompoundTag data, double time)
    {
        if (!this.form.signals.get())
        {
            return;
        }
        if (this.starting)
        {
            this.startSignals.add(() -> this.signal(channel, name, data, time));

            return;
        }
        String summary = time + " | " + channel + " | " + name;
        if (this.signals.size() >= 32)
        {
            this.signals.removeFirst();
        }
        this.signals.addLast(summary);
        BBSMod.events.post(new PhotonSignalEvent(this.form, this.form.photon_fx.get(), channel, name, data, time));
    }

    public List<String> diagnostics()
    {
        List<String> result = new ArrayList<>(this.parameters.diagnostics());
        result.addAll(this.materials.diagnostics());
        result.addAll(this.anchors.diagnostics());
        result.addAll(this.signals);
        result.add(this.simulatedTicks + " / " + this.targetTicks);
        return List.copyOf(result);
    }

    public void close()
    {
        this.parameters.restore();
        this.materials.clear();
        this.anchors.clear();
        this.signals.clear();
        this.postEffects.close();
    }
}
