package elgatopro300.bbsphoton.client.render.photon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.lowdragmc.photon.client.fx.FXRuntime;
import com.lowdragmc.photon.client.gameobject.FXObject;
import com.lowdragmc.photon.client.gameobject.emitter.Emitter;
import com.lowdragmc.photon.client.gameobject.emitter.aratrail.AraTrailEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.beam.BeamEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.data.MaterialSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.RendererSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.CustomShaderMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.IMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.TextureMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.trail.TrailEmitter;
import net.minecraft.client.renderer.ShaderInstance;

import elgatopro300.bbsphoton.forms.PhotonMaterialEntry;
import elgatopro300.bbsphoton.forms.PhotonMaterialValue;

/**
 * Per-instance material overrides of one Photon form (Photon 2.2.x). For every emitter of the running
 * effect with at least one enabled material entry, the slots holding those entries get a copy of their
 * real material (library references unwrapped), the copies receive the entry values, and the emitter's
 * runtime material slot is set to the new list; the shared effect is never written. Values are written
 * only when they change. An emitter whose last entry is disabled gets its slot cleared, which also drops
 * Photon's override render pass.
 */
final class NativePhotonMaterialRuntime
{
    private final Map<FXObject, EmitterOverride> overrides = new IdentityHashMap<>();
    private final List<String> diagnostics = new ArrayList<>();
    private FXRuntime runtime;

    void apply(FXRuntime runtime, List<PhotonMaterialEntry> entries, float filmTicks)
    {
        if (runtime != this.runtime)
        {
            /* A restarted effect has new emitters; the old copies go with the old runtime */
            this.overrides.clear();
            this.runtime = runtime;
        }

        this.diagnostics.clear();

        Map<FXObject, Map<Integer, Map<String, PhotonMaterialValue>>> wanted = this.collect(runtime, entries);

        for (Map.Entry<FXObject, EmitterOverride> entry : new ArrayList<>(this.overrides.entrySet()))
        {
            if (!wanted.containsKey(entry.getKey()))
            {
                entry.getValue().release();
                this.overrides.remove(entry.getKey());
            }
        }

        for (Map.Entry<FXObject, Map<Integer, Map<String, PhotonMaterialValue>>> entry : wanted.entrySet())
        {
            EmitterOverride override = this.overrides.computeIfAbsent(entry.getKey(), EmitterOverride::new);

            override.apply(entry.getValue(), this.diagnostics);
            override.clock.set(Float.isFinite(filmTicks) ? filmTicks : ageOf(entry.getKey()));
        }
    }

    void clear()
    {
        for (EmitterOverride override : this.overrides.values())
        {
            override.release();
        }

        this.overrides.clear();
        this.diagnostics.clear();
        this.runtime = null;
    }

    List<String> diagnostics()
    {
        return List.copyOf(this.diagnostics);
    }

    /** Enabled entry values by emitter, then slot, then variable; unresolved targets are reported. */
    private Map<FXObject, Map<Integer, Map<String, PhotonMaterialValue>>> collect(FXRuntime runtime, List<PhotonMaterialEntry> entries)
    {
        Map<FXObject, Map<Integer, Map<String, PhotonMaterialValue>>> wanted = new LinkedHashMap<>();

        for (PhotonMaterialEntry entry : entries)
        {
            PhotonMaterialValue value = entry.getValue();

            if (!entry.enabled.get() || value == null)
            {
                continue;
            }

            FXObject object = find(runtime, entry.target.get());

            if (renderer(object) == null)
            {
                this.diagnostics.add("material " + entry.target.get() + "/" + entry.slot.get() + "/" + entry.variable.get());

                continue;
            }

            wanted.computeIfAbsent(object, key -> new HashMap<>())
                .computeIfAbsent(entry.slot.get(), key -> new HashMap<>())
                .put(entry.variable.get(), value);
        }

        return wanted;
    }

    private static FXObject find(FXRuntime runtime, String id)
    {
        try
        {
            return runtime.getSceneObject(UUID.fromString(id)) instanceof FXObject object ? object : null;
        }
        catch (IllegalArgumentException e)
        {
            return null;
        }
    }

    /** The per-instance renderer runtime of an emitter, or {@code null} for objects without one. */
    private static RendererSetting.Runtime renderer(FXObject object)
    {
        if (object instanceof ParticleEmitter emitter)
        {
            return emitter.runtime().renderer;
        }
        else if (object instanceof TrailEmitter emitter)
        {
            return emitter.runtime().renderer;
        }
        else if (object instanceof BeamEmitter emitter)
        {
            return emitter.runtime().renderer;
        }
        else if (object instanceof AraTrailEmitter emitter)
        {
            return emitter.runtime().renderer;
        }

        return null;
    }

    private static float ageOf(FXObject object)
    {
        return object instanceof Emitter emitter ? emitter.getAgeF() : Float.NaN;
    }

    /** The copied slots of one emitter instance and the clock its timed materials are drawn at. */
    private static final class EmitterOverride
    {
        private final RendererSetting.Runtime renderer;
        private final NativeTimedMaterial.Clock clock = new NativeTimedMaterial.Clock();
        private final Map<Integer, SlotOverride> slots = new HashMap<>();
        private List<MaterialSetting> authored;
        private List<MaterialSetting> list;

        EmitterOverride(FXObject object)
        {
            this.renderer = renderer(object);
        }

        void apply(Map<Integer, Map<String, PhotonMaterialValue>> values, List<String> diagnostics)
        {
            if (this.list == null)
            {
                this.authored = new ArrayList<>(this.renderer.getMaterials());
                this.list = new ArrayList<>(this.authored);
            }

            boolean changed = false;

            for (Map.Entry<Integer, SlotOverride> entry : this.slots.entrySet())
            {
                /* A slot whose entries were all disabled goes back to the authored values */
                if (!values.containsKey(entry.getKey()))
                {
                    entry.getValue().write(Map.of());
                }
            }

            for (Map.Entry<Integer, Map<String, PhotonMaterialValue>> entry : values.entrySet())
            {
                int index = entry.getKey();

                if (index < 0 || index >= this.authored.size())
                {
                    diagnostics.add("material slot " + index);

                    continue;
                }

                SlotOverride slot = this.slots.get(index);

                if (slot == null)
                {
                    slot = SlotOverride.create(this.authored.get(index), this.clock);

                    if (slot == null)
                    {
                        diagnostics.add("material type " + NativePhotonMaterials.typeOf(NativePhotonMaterials.unwrap(this.authored.get(index).getMaterial())));

                        continue;
                    }

                    this.slots.put(index, slot);
                    this.list.set(index, slot.setting);
                    changed = true;
                }

                slot.write(entry.getValue());
            }

            if (this.slots.isEmpty())
            {
                /* Nothing could be copied (unknown material types): no list, so no override pass */
                if (this.renderer.materials.isOverridden())
                {
                    this.renderer.materials.clear();
                }
            }
            else if (changed || !this.renderer.materials.isOverridden())
            {
                this.renderer.materials.set(new ArrayList<>(this.list));
            }
        }

        void release()
        {
            this.renderer.materials.clear();
        }
    }

    /**
     * One copied slot: the authored material, its writable copy, the slot wrapping it and the last values.
     * A custom shader copy also keeps the authored uniform values, since its uniforms are written on the
     * shader at each draw (the enabled values, the authored ones for the rest).
     */
    private static final class SlotOverride
    {
        private final IMaterial raw;
        private final IMaterial copy;
        private final Map<String, PhotonMaterialValue> uniforms;
        private MaterialSetting setting;
        private Map<String, PhotonMaterialValue> applied = Map.of();

        private SlotOverride(IMaterial raw, IMaterial copy)
        {
            this.raw = raw;
            this.copy = copy;
            this.uniforms = copy instanceof CustomShaderMaterial custom ? NativeCustomShaderMaterials.values(custom) : null;
        }

        static SlotOverride create(MaterialSetting authored, NativeTimedMaterial.Clock clock)
        {
            IMaterial raw = NativePhotonMaterials.unwrap(authored.getMaterial());

            if (!NativeMaterialWriters.writable(raw))
            {
                return null;
            }

            /* A custom shader copy compiles its own program (once per instance) */
            SlotOverride slot = new SlotOverride(raw, raw.copy());
            /* Photon checks instanceof TextureMaterial in one render path, so texture copies stay unwrapped */
            IMaterial drawn = slot.copy instanceof TextureMaterial ? slot.copy
                : new NativeTimedMaterial(slot.copy, clock, slot.uniforms == null ? null : slot::writeUniforms);

            slot.setting = copySetting(authored, drawn);

            return slot;
        }

        /** A new slot with the authored slot's render state and {@code material}. */
        private static MaterialSetting copySetting(MaterialSetting authored, IMaterial material)
        {
            MaterialSetting setting = new MaterialSetting(material);

            setting.setRenderStateSource(authored.getRenderStateSource());
            setting.setCull(authored.isCull());
            setting.setDepthTest(authored.isDepthTest());
            setting.setDepthMask(authored.isDepthMask());
            setting.getBlendMode().setEnableBlend(authored.getBlendMode().isEnableBlend());
            setting.getBlendMode().setSrcColorFactor(authored.getBlendMode().getSrcColorFactor());
            setting.getBlendMode().setDstColorFactor(authored.getBlendMode().getDstColorFactor());
            setting.getBlendMode().setSrcAlphaFactor(authored.getBlendMode().getSrcAlphaFactor());
            setting.getBlendMode().setDstAlphaFactor(authored.getBlendMode().getDstAlphaFactor());
            setting.getBlendMode().setBlendFunc(authored.getBlendMode().getBlendFunc());

            return setting;
        }

        void write(Map<String, PhotonMaterialValue> values)
        {
            if (values.equals(this.applied))
            {
                return;
            }

            NativeMaterialWriters.write(this.copy, this.raw, values);
            this.applied = Map.copyOf(values);
        }

        /** Custom shaders: every editable uniform, at its enabled value or else its authored one. */
        private void writeUniforms(ShaderInstance shader)
        {
            /* Authored values first, then the enabled ones over them; no allocation per draw */
            NativeCustomShaderMaterials.write(shader, this.uniforms, this.uniforms);
            NativeCustomShaderMaterials.write(shader, this.applied, this.uniforms);
        }
    }
}
