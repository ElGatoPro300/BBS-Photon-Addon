package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.l10n.L10n;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import elgatopro300.bbsphoton.client.render.photon.PhotonObjectCatalog;

/**
 * The names the panels show for the objects of an effect and their properties. The entries store the UUID of an object and the path of a
 * property, which say nothing to the user. Names that repeat are told apart by the start of the UUID.
 */
public final class PhotonObjectNames
{
    private static final int SHORT_ID = 8;
    /** Between an object and its property, as in the titles of the materials. */
    private static final String SEPARATOR = " \u203a ";

    private final Map<String, String> objects = new LinkedHashMap<>();
    private final Map<String, List<PhotonObjectCatalog.PropertyInfo>> properties = new HashMap<>();

    public static String join(String object, String property)
    {
        return property.isEmpty() ? object : object + SEPARATOR + property;
    }

    private static String shortId(String id)
    {
        return id.length() > SHORT_ID ? id.substring(0, SHORT_ID) : id;
    }

    public PhotonObjectNames(String effectId)
    {
        List<PhotonObjectCatalog.ObjectInfo> catalog = PhotonObjectCatalog.inspect(effectId);
        Set<String> names = new HashSet<>();
        Set<String> repeated = new HashSet<>();

        for (PhotonObjectCatalog.ObjectInfo object : catalog)
        {
            if (!names.add(object.name()))
            {
                repeated.add(object.name());
            }
        }

        for (PhotonObjectCatalog.ObjectInfo object : catalog)
        {
            boolean unclear = object.name().isBlank() || repeated.contains(object.name());

            this.objects.put(object.id(), unclear ? (object.name() + " (" + shortId(object.id()) + ")").trim() : object.name());
            this.properties.put(object.id(), object.properties());
        }
    }

    /** The objects of the effect: what is shown for each one, and its UUID. */
    public Map<String, String> objects()
    {
        Map<String, String> choices = new LinkedHashMap<>();

        this.objects.forEach((id, name) -> choices.put(name, id));

        return choices;
    }

    /** The name of an object, a notice when the effect does not have it, or nothing when none was chosen. */
    public String object(String id)
    {
        if (id.isBlank())
        {
            return "";
        }

        String name = this.objects.get(id);

        return name == null ? L10n.lang("bbs_photon.runtime.missing_object").format(shortId(id)).get() : name;
    }

    public List<PhotonObjectCatalog.PropertyInfo> properties(String object)
    {
        return this.properties.getOrDefault(object, List.of());
    }

    /** The name of a property of an object, or its path when the object does not have it. */
    public String property(String object, String path)
    {
        for (PhotonObjectCatalog.PropertyInfo property : this.properties(object))
        {
            if (property.path().equals(path))
            {
                return property.label();
            }
        }

        return path;
    }
}
