package elgatopro300.bbsphoton.client.render.photon;

import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.IMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.MaterialContext;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.MaterialRenderState;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.ShaderInstance;

/**
 * Runtime-only wrapper of a copied material that draws it at the instance's own time. In the world the
 * shaders' {@code GameTime} is the world clock (Photon sets it from the particle time only in its editor
 * scene), so material animation would keep running while a film is paused and ignore scrubbing. Between
 * {@link #begin} and {@link #end} (the material's draw) the shader game time is set from {@link Clock},
 * which also drives KilaGraph's {@code kg_Time}, then restored. Never serialized; compared by identity.
 */
final class NativeTimedMaterial implements IMaterial
{
    private static final float DAY_TICKS = 24000F;

    private final IMaterial delegate;
    private final Clock clock;
    private float previousGameTime;
    private boolean timed;

    NativeTimedMaterial(IMaterial delegate, Clock clock)
    {
        this.delegate = delegate;
        this.clock = clock;
    }

    IMaterial delegate()
    {
        return this.delegate;
    }

    @Override
    public ShaderInstance begin(MaterialContext context)
    {
        float ticks = this.clock.ticks();

        this.timed = Float.isFinite(ticks);

        if (this.timed)
        {
            long whole = (long) Math.floor(ticks);

            this.previousGameTime = RenderSystem.getShaderGameTime();
            RenderSystem.setShaderGameTime(whole, ticks - whole);
        }

        return this.delegate.begin(context);
    }

    @Override
    public void end(MaterialContext context)
    {
        this.delegate.end(context);

        if (this.timed)
        {
            /* setShaderGameTime takes ticks; a zero day plus the old fraction of a day restores it */
            RenderSystem.setShaderGameTime(0L, this.previousGameTime * DAY_TICKS);
            this.timed = false;
        }
    }

    @Override
    public IGuiTexture preview()
    {
        return this.delegate.preview();
    }

    @Override
    public long getUsedChannelMask()
    {
        return this.delegate.getUsedChannelMask();
    }

    @Override
    public boolean usesCustomData()
    {
        return this.delegate.usesCustomData();
    }

    @Override
    public int[] requiredCustomChannels()
    {
        return this.delegate.requiredCustomChannels();
    }

    @Override
    public MaterialRenderState getPreferredRenderState()
    {
        return this.delegate.getPreferredRenderState();
    }

    @Override
    public IMaterial copy()
    {
        return new NativeTimedMaterial(this.delegate.copy(), this.clock);
    }

    /** The time, in ticks, one instance's materials are drawn at; not finite to keep the world clock. */
    static final class Clock
    {
        private float ticks = Float.NaN;

        float ticks()
        {
            return this.ticks;
        }

        void set(float ticks)
        {
            this.ticks = ticks;
        }
    }
}
