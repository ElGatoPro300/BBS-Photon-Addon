package elgatopro300.bbsphoton.client.render.photon;

import java.util.ArrayList;
import java.util.List;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.gameobject.FXObject;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.aratrail.AraTrailEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.beam.BeamEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.data.MaterialSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.CustomShaderMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.IMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.ShaderGraphMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.SpriteMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.TextureMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.UIResourceMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.kila.KilaMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.trail.TrailEmitter;

import elgatopro300.bbsphoton.forms.PhotonMaterialDescriptor;

/**
 * Photon 2.2.x material catalog: every emitter of the authored effect, every slot of its renderer material
 * list, and the editable variables of each material type the addon supports. A slot that references a
 * library material is unwrapped first, so the variables described are the real material's.
 */
final class NativePhotonMaterials
{
    static final String SHADER_GRAPH = "shader_graph";
    static final String TEXTURE = "texture";
    static final String SPRITE = "sprite";
    static final String CUSTOM_SHADER = "custom_shader";
    static final String KILA = "kila";

    private NativePhotonMaterials()
    {}

    static PhotonMaterialSnapshot inspect(String effectId)
    {
        FX fx = NativePhotonAssets.effect(effectId);

        if (fx == null)
        {
            return PhotonMaterialSnapshot.EMPTY;
        }

        Sink sink = new Sink();

        for (IFXObject object : fx.getFxData().objects())
        {
            if (!(object instanceof FXObject target))
            {
                continue;
            }

            List<MaterialSetting> materials = authoredMaterials(target);

            for (int slot = 0; slot < materials.size(); slot++)
            {
                Slot context = new Slot(target.id().toString(), target.getName(), slot);

                describe(materials.get(slot).getMaterial(), context, sink);
            }
        }

        return new PhotonMaterialSnapshot(sink.descriptors, sink.unsupported);
    }

    /** The authored material list of an emitter, or an empty list for objects without a renderer. */
    static List<MaterialSetting> authoredMaterials(FXObject object)
    {
        if (object instanceof ParticleEmitter emitter)
        {
            return emitter.config.renderer.getMaterials();
        }
        else if (object instanceof TrailEmitter emitter)
        {
            return emitter.config.renderer.getMaterials();
        }
        else if (object instanceof BeamEmitter emitter)
        {
            return emitter.getConfig().renderer.getMaterials();
        }
        else if (object instanceof AraTrailEmitter emitter)
        {
            return emitter.config.renderer.getMaterials();
        }

        return List.of();
    }

    /** A library reference resolved to the material it points at; any other material as it is. */
    static IMaterial unwrap(IMaterial material)
    {
        return material instanceof UIResourceMaterial reference ? reference.getRawMaterial() : material;
    }

    static String typeOf(IMaterial material)
    {
        if (material instanceof ShaderGraphMaterial)
        {
            return SHADER_GRAPH;
        }
        else if (material instanceof TextureMaterial)
        {
            return TEXTURE;
        }
        else if (material instanceof SpriteMaterial)
        {
            return SPRITE;
        }
        else if (material instanceof CustomShaderMaterial)
        {
            return CUSTOM_SHADER;
        }
        else if (material instanceof KilaMaterial)
        {
            return KILA;
        }

        return material.getClass().getSimpleName();
    }

    private static void describe(IMaterial authored, Slot slot, Sink sink)
    {
        IMaterial material = unwrap(authored);
        String type = typeOf(material);
        String reference = authored instanceof UIResourceMaterial resource ? resource.getResourcePath().toString() : "";

        if (material instanceof ShaderGraphMaterial graph)
        {
            NativeGraphMaterials.describe(graph, slot.with(type, reference), sink);
        }
        else if (material instanceof TextureMaterial texture)
        {
            NativeTextureMaterials.describeTexture(texture, slot.with(type, reference), sink);
        }
        else if (material instanceof SpriteMaterial sprite)
        {
            NativeTextureMaterials.describeSprite(sprite, slot.with(type, reference), sink);
        }
        else if (material instanceof CustomShaderMaterial custom)
        {
            NativeCustomShaderMaterials.describe(custom, slot.with(type, reference), sink);
        }
        else if (material instanceof KilaMaterial kila)
        {
            NativeKilaMaterials.describe(kila, slot.with(type, reference), sink);
        }
        else
        {
            /* Material types the addon does not know */
            sink.unsupported(slot.with(type, reference), "", "material_type");
        }
    }

    /** Where a material sits: its object and slot, then its type and library reference once known. */
    record Slot(String target, String objectName, int slot, String materialType, String reference)
    {
        Slot(String target, String objectName, int slot)
        {
            this(target, objectName, slot, "", "");
        }

        Slot with(String materialType, String reference)
        {
            return new Slot(this.target, this.objectName, this.slot, materialType, reference);
        }

        /** The material label: the given name, or the library reference when the slot points at one. */
        String label(String name)
        {
            return this.reference.isEmpty() ? name : this.reference;
        }
    }

    /** Collects what the describers find. */
    static final class Sink
    {
        private final List<PhotonMaterialDescriptor> descriptors = new ArrayList<>();
        private final List<PhotonMaterialSnapshot.Unsupported> unsupported = new ArrayList<>();

        void add(PhotonMaterialDescriptor descriptor)
        {
            this.descriptors.add(descriptor);
        }

        void unsupported(Slot slot, String variable, String reason)
        {
            this.unsupported.add(new PhotonMaterialSnapshot.Unsupported(slot.target(), slot.objectName(), slot.slot(),
                slot.materialType(), variable, reason));
        }
    }
}
