package elgatopro300.bbsphoton.client.render.photon;

import java.util.LinkedHashMap;
import java.util.Map;

import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.lowdraglib2.math.HDRColor;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.CustomShaderMaterial;
import com.mojang.blaze3d.shaders.Uniform;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.joml.Vector4f;

import elgatopro300.bbsphoton.forms.PhotonMaterialDescriptor;
import elgatopro300.bbsphoton.forms.PhotonMaterialKind;
import elgatopro300.bbsphoton.forms.PhotonMaterialValue;

/**
 * Custom shader materials (a hand-written shader json). Their editable uniforms are read from the
 * material's public serialization, which already leaves out the engine-managed ones (matrices, fog, screen
 * size, game time, {@code U_*}, the dynamic lights): one to four floats, one int, or an HDR colour. The
 * values are written on the shader the material returns from {@code begin()}, right before its draw, since
 * the material keeps its LDLib2 shader holder private.
 */
final class NativeCustomShaderMaterials
{
    private NativeCustomShaderMaterials()
    {}

    static void describe(CustomShaderMaterial material, NativePhotonMaterials.Slot slot, NativePhotonMaterials.Sink sink)
    {
        String label = slot.label(material.getShaderLocation().toString());
        CompoundTag uniforms = shaderData(material).getCompound("uniforms");

        for (Map.Entry<String, PhotonMaterialValue> entry : values(material).entrySet())
        {
            sink.add(new PhotonMaterialDescriptor(slot.target(), slot.objectName(), slot.slot(), slot.materialType(),
                label, entry.getKey(), entry.getValue()));
        }

        for (String name : uniforms.getAllKeys())
        {
            if (value(uniforms.get(name)) == null)
            {
                sink.unsupported(slot, name, "value_type");
            }
        }
    }

    /** The authored value of every editable uniform, in the order the shader declares them. */
    static Map<String, PhotonMaterialValue> values(CustomShaderMaterial material)
    {
        CompoundTag data = shaderData(material);
        CompoundTag uniforms = data.getCompound("uniforms");
        CompoundTag hdr = data.getCompound("hdrUniforms");
        Map<String, PhotonMaterialValue> values = new LinkedHashMap<>();

        for (String name : uniforms.getAllKeys())
        {
            HDRColor color = hdr.contains(name) ? HDRColor.CODEC.parse(NbtOps.INSTANCE, hdr.get(name)).result().orElse(null) : null;
            PhotonMaterialValue value = color != null
                ? PhotonMaterialValue.numbers(PhotonMaterialKind.HDR_COLOR, color.baseARGB(), color.getIntensity())
                : value(uniforms.get(name));

            if (value != null)
            {
                values.put(name, value);
            }
        }

        return values;
    }

    /**
     * Write {@code values} on the uniforms of {@code shader}. Only a value whose kind is the kind the
     * material declares for that name ({@code shape}) is written: an entry left from an older version of the
     * shader (a {@code vec3} that became a {@code float}, a float that became an int) would otherwise write
     * past the uniform's buffer, or into the float buffer of an int uniform, which does not exist.
     */
    static void write(ShaderInstance shader, Map<String, PhotonMaterialValue> values, Map<String, PhotonMaterialValue> shape)
    {
        if (shader == null)
        {
            return;
        }

        for (Map.Entry<String, PhotonMaterialValue> entry : values.entrySet())
        {
            PhotonMaterialValue declared = shape.get(entry.getKey());
            Uniform uniform = shader.getUniform(entry.getKey());

            if (uniform != null && declared != null && declared.kind() == entry.getValue().kind())
            {
                write(uniform, entry.getValue());
            }
        }
    }

    private static void write(Uniform uniform, PhotonMaterialValue value)
    {
        switch (value.kind())
        {
            case FLOAT -> uniform.set((float) value.number(0));
            case INT -> uniform.set((int) Math.round(value.number(0)));
            case VEC2 -> uniform.set((float) value.number(0), (float) value.number(1));
            case VEC3 -> uniform.set((float) value.number(0), (float) value.number(1), (float) value.number(2));
            case VEC4 -> uniform.set((float) value.number(0), (float) value.number(1), (float) value.number(2), (float) value.number(3));
            case HDR_COLOR ->
            {
                /* LDLib2 uploads HDR uniforms premultiplied with alpha pinned to 1 */
                Vector4f color = HDRColor.fromARGB((int) Math.round(value.number(0))).withIntensity((float) value.number(1)).toVector4fOpaque();

                uniform.set(color.x, color.y, color.z, color.w);
            }
            default ->
            {}
        }
    }

    private static CompoundTag shaderData(CustomShaderMaterial material)
    {
        Tag tag = material.serializeAdditionalNBT(Platform.getFrozenRegistry());

        return tag instanceof CompoundTag compound ? compound.getCompound("shaderData") : new CompoundTag();
    }

    /** One to four floats or a single int; anything else (matrices, int vectors) is not exposed. */
    private static PhotonMaterialValue value(Tag tag)
    {
        if (tag instanceof IntArrayTag ints && ints.size() == 1)
        {
            return PhotonMaterialValue.numbers(PhotonMaterialKind.INT, ints.getAsIntArray()[0]);
        }
        else if (tag instanceof ListTag floats && floats.size() >= 1 && floats.size() <= 4)
        {
            double[] numbers = new double[floats.size()];

            for (int i = 0; i < numbers.length; i++)
            {
                numbers[i] = floats.getFloat(i);
            }

            PhotonMaterialKind kind = switch (numbers.length)
            {
                case 1 -> PhotonMaterialKind.FLOAT;
                case 2 -> PhotonMaterialKind.VEC2;
                case 3 -> PhotonMaterialKind.VEC3;
                default -> PhotonMaterialKind.VEC4;
            };

            return PhotonMaterialValue.numbers(kind, numbers);
        }

        return null;
    }
}
