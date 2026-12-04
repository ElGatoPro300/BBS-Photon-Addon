package elgatopro300.bbsphoton.client.render.photon;

import java.util.Map;

import com.lowdragmc.kilagraph.rendertype.RenderTypeGraphTypes;
import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.lowdraglib2.math.HDRColor;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.CustomShaderMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.IMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.ShaderGraphMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.SpriteMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.TextureMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.kila.KilaMaterial;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import elgatopro300.bbsphoton.forms.PhotonMaterialKind;
import elgatopro300.bbsphoton.forms.PhotonMaterialValue;

/**
 * Write the enabled entry values of one material slot onto the instance's copy of that material. Each
 * call writes the full set: a variable absent from {@code values} goes back to the authored value of the
 * original material ({@code raw}), so disabling an entry restores it. Only public Photon API is used.
 */
final class NativeMaterialWriters
{
    private NativeMaterialWriters()
    {}

    /** Whether the addon can write values onto this material type. */
    static boolean writable(IMaterial material)
    {
        return material instanceof ShaderGraphMaterial || material instanceof TextureMaterial || material instanceof SpriteMaterial
            || material instanceof CustomShaderMaterial || material instanceof KilaMaterial;
    }

    static void write(IMaterial copy, IMaterial raw, Map<String, PhotonMaterialValue> values)
    {
        if (copy instanceof ShaderGraphMaterial graph && raw instanceof ShaderGraphMaterial authored)
        {
            writeGraph(graph, authored, values);
        }
        else if (copy instanceof TextureMaterial texture && raw instanceof TextureMaterial authored)
        {
            writeTexture(texture, authored, values);
        }
        else if (copy instanceof SpriteMaterial sprite && raw instanceof SpriteMaterial authored)
        {
            writeSprite(sprite, authored, values);
        }
        else if (copy instanceof KilaMaterial kila && raw instanceof KilaMaterial authored)
        {
            NativeKilaMaterials.write(kila, authored, values);
        }
        /* Custom shader values are written on the shader at each draw (NativeCustomShaderMaterials) */
    }

    /**
     * Rebuild the copy's overrides from the original's plus the entry values, through the material's
     * public NBT: Photon then rebuilds its value store on the next draw (two small CPU maps).
     */
    private static void writeGraph(ShaderGraphMaterial copy, ShaderGraphMaterial raw, Map<String, PhotonMaterialValue> values)
    {
        Tag serialized = raw.serializeAdditionalNBT(Platform.getFrozenRegistry());
        CompoundTag tag = serialized instanceof CompoundTag compound ? compound.copy() : new CompoundTag();
        CompoundTag overrides = tag.getCompound("overrides");

        for (Map.Entry<String, PhotonMaterialValue> entry : values.entrySet())
        {
            Tag encoded = encode(entry.getValue(), NativeGraphMaterials.authored(raw, entry.getKey()));

            if (encoded != null)
            {
                overrides.put(entry.getKey(), encoded);
            }
        }

        tag.put("overrides", overrides);
        copy.deserializeAdditionalNBT(tag, Platform.getFrozenRegistry());
    }

    /** An entry value in the self-describing form ShaderGraphMaterial persists its overrides in. */
    private static Tag encode(PhotonMaterialValue value, Object authored)
    {
        return switch (value.kind())
        {
            case FLOAT -> FloatTag.valueOf((float) value.number(0));
            case INT, COLOR -> IntTag.valueOf((int) Math.round(value.number(0)));
            case BOOL -> ByteTag.valueOf(value.number(0) != 0D);
            case VEC2, VEC3, VEC4 -> floats(value);
            case HDR_COLOR -> typed("hdr_color", HDRColor.CODEC.encodeStart(NbtOps.INSTANCE, hdr(value)).result().orElse(null));
            case TEXTURE -> authored instanceof RenderTypeGraphTypes.Sampler2DValue sampler
                ? typed("sampler", RenderTypeGraphTypes.SAMPLER2D_CODEC.encodeStart(NbtOps.INSTANCE, sampler.withLocation(value.text())).result().orElse(null))
                : null;
        };
    }

    private static void writeTexture(TextureMaterial copy, TextureMaterial raw, Map<String, PhotonMaterialValue> values)
    {
        PhotonMaterialValue texture = typed(values, NativeTextureMaterials.VARIABLE_TEXTURE, PhotonMaterialKind.TEXTURE);
        PhotonMaterialValue color = typed(values, NativeTextureMaterials.VARIABLE_HDR, PhotonMaterialKind.HDR_COLOR);
        PhotonMaterialValue discard = typed(values, NativeTextureMaterials.VARIABLE_DISCARD, PhotonMaterialKind.FLOAT);
        ResourceLocation location = texture == null ? null : ResourceLocation.tryParse(texture.text());

        copy.setTexture(location != null ? location : raw.getTexture());
        if (color != null)
        {
            copy.setHdr(hdr(color));
        }
        else if (raw.getHdr() != null)
        {
            copy.setHdr(raw.getHdr().copy());
        }
        copy.setDiscardThreshold(discard != null ? (float) discard.number(0) : raw.getDiscardThreshold());
    }

    private static void writeSprite(SpriteMaterial copy, SpriteMaterial raw, Map<String, PhotonMaterialValue> values)
    {
        PhotonMaterialValue sprite = typed(values, NativeTextureMaterials.VARIABLE_SPRITE, PhotonMaterialKind.TEXTURE);
        ResourceLocation location = sprite == null ? null : ResourceLocation.tryParse(sprite.text());

        copy.spriteLocation = location != null ? location : raw.spriteLocation;
    }

    /** The value of {@code name} when it has the expected kind; an entry left from another material type has not. */
    private static PhotonMaterialValue typed(Map<String, PhotonMaterialValue> values, String name, PhotonMaterialKind kind)
    {
        PhotonMaterialValue value = values.get(name);

        return value != null && value.kind() == kind ? value : null;
    }

    private static HDRColor hdr(PhotonMaterialValue value)
    {
        return HDRColor.fromARGB((int) Math.round(value.number(0))).withIntensity((float) value.number(1));
    }

    private static ListTag floats(PhotonMaterialValue value)
    {
        ListTag list = new ListTag();

        for (double number : value.numbers())
        {
            list.add(FloatTag.valueOf((float) number));
        }

        return list;
    }

    private static Tag typed(String type, Tag data)
    {
        if (data == null)
        {
            return null;
        }

        CompoundTag tag = new CompoundTag();

        tag.putString("type", type);
        tag.put("data", data);

        return tag;
    }
}
