package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.timeline.AnimatedPropertyType;
import com.lowdragmc.photon.client.gameobject.FXObject;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.RuntimeBinding;

/** Reads authored metadata without constructing, emitting or modifying a runtime. */
public final class PhotonObjectCatalog
{
    private PhotonObjectCatalog()
    {}

    /**
     * The loaded definition of an effect, only to be compared: Photon loads another one after the effect is exported or the resources are
     * reloaded. {@code null} when it cannot be loaded.
     */
    public static Object definition(String effectId)
    {
        return effectId.isBlank() ? null : NativePhotonAssets.effect(effectId);
    }

    public static List<ObjectInfo> inspect(String effectId)
    {
        List<ObjectInfo> result = new ArrayList<>();
        FX fx = effectId.isBlank() ? null : NativePhotonAssets.effect(effectId);
        if (fx == null)
        {
            return result;
        }
        for (IFXObject object : fx.getFxData().objects())
        {
            if (!(object instanceof FXObject target))
            {
                continue;
            }
            List<PropertyInfo> properties = new ArrayList<>();
            Set<String> labels = new HashSet<>();
            for (AnimatedPropertyType property : target.getFXObjectType().animatableProperties(target))
            {
                if (property.path().startsWith("config."))
                {
                    String path = property.path().substring(7);
                    RuntimeBinding binding = target.getFXObjectType().resolveRuntimeBinding(target, path);
                    if (binding != null)
                    {
                        String label = label(path, binding.labelKey);
                        if (!labels.add(label))
                        {
                            label += " (" + path + ")";
                        }
                        properties.add(new PropertyInfo(path, binding.type.name(), binding.slot(target).authored(), label));
                    }
                }
            }
            result.add(new ObjectInfo(target.id().toString(), target.getName(), List.copyOf(properties)));
        }
        return List.copyOf(result);
    }

    /** The name Photon shows for a property, after the module it is in: several modules have an "Enable" or a "Color". */
    private static String label(String path, String labelKey)
    {
        int dot = path.lastIndexOf('.');
        String name = labelKey != null && I18n.exists(labelKey) ? I18n.get(labelKey) : path.substring(dot + 1);

        return dot < 0 ? name : path.substring(0, dot) + " \u203a " + name;
    }

    /**
     * @param value what the effect has authored for the property, as Photon holds it (a number, a function, a vector...)
     * @param label the name of the property for the user, unique in its object
     */
    public record PropertyInfo(String path, String kind, Object value, String label)
    {}

    public record ObjectInfo(String id, String name, List<PropertyInfo> properties)
    {}
}
