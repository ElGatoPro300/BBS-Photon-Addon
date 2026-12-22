package elgatopro300.bbsphoton.client.render.photon;

import java.util.ArrayList;
import java.util.List;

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
        FX fx = NativePhotonAssets.effect(effectId);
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
            for (AnimatedPropertyType property : target.getFXObjectType().animatableProperties(target))
            {
                if (property.path().startsWith("config."))
                {
                    String path = property.path().substring(7);
                    RuntimeBinding binding = target.getFXObjectType().resolveRuntimeBinding(target, path);
                    if (binding != null)
                    {
                        properties.add(new PropertyInfo(path, binding.type.name(), binding.slot(target).authored()));
                    }
                }
            }
            result.add(new ObjectInfo(target.id().toString(), target.getName(), List.copyOf(properties)));
        }
        return List.copyOf(result);
    }

    /** @param value what the effect has authored for the property, as Photon holds it (a number, a function, a vector...) */
    public record PropertyInfo(String path, String kind, Object value)
    {}

    public record ObjectInfo(String id, String name, List<PropertyInfo> properties)
    {}
}
