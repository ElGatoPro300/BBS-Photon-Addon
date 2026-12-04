package elgatopro300.bbsphoton.client.render.photon;

import com.lowdragmc.kilagraph.rendertype.RenderTypeGraphTypes;
import com.lowdragmc.kilagraph.rendertype.compiler.CompiledShaderGraph;
import com.lowdragmc.kilagraph.rendertype.compiler.GlslType;
import com.lowdragmc.kilagraph.rendertype.compiler.MaterialUniformLayout;
import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.lowdraglib2.math.HDRColor;
import com.lowdragmc.lowdraglib2.nodegraphtookit.model.variable.VariableDeclarationModelBase;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.ShaderGraphMaterial;
import com.lowdragmc.photon.client.shadergraph.runtime.ShaderGraphRuntime;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import elgatopro300.bbsphoton.forms.PhotonMaterialDescriptor;
import elgatopro300.bbsphoton.forms.PhotonMaterialKind;
import elgatopro300.bbsphoton.forms.PhotonMaterialValue;

/**
 * Describes the exposed variables of a shader graph material: the graph's variables that became a uniform
 * or a sampler of the compiled shader (what Photon's own inspector shows), each with the material's
 * override when it has one, else the graph default. Overrides are read from the material's public NBT, so
 * no private state is touched.
 */
final class NativeGraphMaterials
{
    private NativeGraphMaterials()
    {}

    static void describe(ShaderGraphMaterial material, NativePhotonMaterials.Slot slot, NativePhotonMaterials.Sink sink)
    {
        ShaderGraphRuntime.Entry entry = ShaderGraphRuntime.get(material.getGraphPath());

        if (entry == null || entry.getGraph() == null || entry.getCompiled() == null)
        {
            sink.unsupported(slot, "", "graph_unavailable");

            return;
        }

        CompiledShaderGraph compiled = entry.getCompiled();
        CompoundTag overrides = overrides(material);
        String label = slot.label(material.getGraphPath().toString());

        for (VariableDeclarationModelBase declaration : entry.getGraph().graphModel.getGraphVariableModels())
        {
            if (declaration == null)
            {
                continue;
            }

            String name = declaration.getName();

            if (!compiled.uniformFields().containsKey(name) && !compiled.variableSamplers().containsKey(name))
            {
                continue;
            }

            Object fallback = declaration.tryGetDefaultValue(declaration.getDataType()).result().orElse(null);
            Object override = decode(overrides.get(name));
            Object authored = override != null && fallback != null && fallback.getClass().isInstance(override) ? override : fallback;
            PhotonMaterialValue value = value(authored, compiled.uniformFields().get(name));

            if (value == null)
            {
                sink.unsupported(slot, name, reason(authored));

                continue;
            }

            sink.add(new PhotonMaterialDescriptor(slot.target(), slot.objectName(), slot.slot(), slot.materialType(),
                label, name, value));
        }
    }

    /**
     * The authored value of one variable: the material's override when it has one of the default's type,
     * else the graph default; {@code null} when the graph or the variable is unavailable.
     */
    static Object authored(ShaderGraphMaterial material, String name)
    {
        ShaderGraphRuntime.Entry entry = ShaderGraphRuntime.get(material.getGraphPath());

        if (entry == null || entry.getGraph() == null)
        {
            return null;
        }

        for (VariableDeclarationModelBase declaration : entry.getGraph().graphModel.getGraphVariableModels())
        {
            if (declaration != null && name.equals(declaration.getName()))
            {
                Object fallback = declaration.tryGetDefaultValue(declaration.getDataType()).result().orElse(null);
                Object override = decode(overrides(material).get(name));

                return override != null && fallback != null && fallback.getClass().isInstance(override) ? override : fallback;
            }
        }

        return null;
    }

    /** The {@code overrides} compound of the material's serialized form (empty when it has none). */
    static CompoundTag overrides(ShaderGraphMaterial material)
    {
        Tag tag = material.serializeAdditionalNBT(Platform.getFrozenRegistry());

        return tag instanceof CompoundTag compound ? compound.getCompound("overrides") : new CompoundTag();
    }

    /** The value types Photon writes into the overrides compound (see ShaderGraphMaterial). */
    private static Object decode(Tag tag)
    {
        if (tag instanceof FloatTag value)
        {
            return value.getAsFloat();
        }
        else if (tag instanceof IntTag value)
        {
            return value.getAsInt();
        }
        else if (tag instanceof ByteTag value)
        {
            return value.getAsByte() != 0;
        }
        else if (tag instanceof ListTag list)
        {
            return switch (list.size())
            {
                case 2 -> new Vector2f(list.getFloat(0), list.getFloat(1));
                case 3 -> new Vector3f(list.getFloat(0), list.getFloat(1), list.getFloat(2));
                case 4 -> new Vector4f(list.getFloat(0), list.getFloat(1), list.getFloat(2), list.getFloat(3));
                default -> null;
            };
        }
        else if (tag instanceof CompoundTag compound)
        {
            return switch (compound.getString("type"))
            {
                case "sampler" -> RenderTypeGraphTypes.SAMPLER2D_CODEC.parse(NbtOps.INSTANCE, compound.get("data")).result().orElse(null);
                case "hdr_color" -> HDRColor.CODEC.parse(NbtOps.INSTANCE, compound.get("data")).result().orElse(null);
                default -> null;
            };
        }

        return null;
    }

    /** A graph value as an entry value, or {@code null} for types that cannot be keyed (gradients, curves). */
    private static PhotonMaterialValue value(Object value, MaterialUniformLayout.Field field)
    {
        if (value instanceof Float number)
        {
            return PhotonMaterialValue.numbers(PhotonMaterialKind.FLOAT, number);
        }
        else if (value instanceof Integer number)
        {
            /* An int variable and a colour (ARGB) one are both Integers; the uniform type tells them apart */
            boolean color = field != null && field.type() == GlslType.VEC4;

            return PhotonMaterialValue.numbers(color ? PhotonMaterialKind.COLOR : PhotonMaterialKind.INT, number);
        }
        else if (value instanceof Boolean flag)
        {
            return PhotonMaterialValue.numbers(PhotonMaterialKind.BOOL, flag ? 1D : 0D);
        }
        else if (value instanceof Vector2f vector)
        {
            return PhotonMaterialValue.numbers(PhotonMaterialKind.VEC2, vector.x, vector.y);
        }
        else if (value instanceof Vector3f vector)
        {
            return PhotonMaterialValue.numbers(PhotonMaterialKind.VEC3, vector.x, vector.y, vector.z);
        }
        else if (value instanceof Vector4f vector)
        {
            return PhotonMaterialValue.numbers(PhotonMaterialKind.VEC4, vector.x, vector.y, vector.z, vector.w);
        }
        else if (value instanceof HDRColor color)
        {
            return PhotonMaterialValue.numbers(PhotonMaterialKind.HDR_COLOR, color.baseARGB(), color.getIntensity());
        }
        else if (value instanceof RenderTypeGraphTypes.Sampler2DValue sampler)
        {
            return PhotonMaterialValue.text(PhotonMaterialKind.TEXTURE, sampler.location());
        }

        return null;
    }

    private static String reason(Object value)
    {
        if (value instanceof RenderTypeGraphTypes.GradientValue)
        {
            return "gradient";
        }
        else if (value instanceof RenderTypeGraphTypes.CurveValue)
        {
            return "curve";
        }

        return value == null ? "no_default" : "value_type";
    }
}
