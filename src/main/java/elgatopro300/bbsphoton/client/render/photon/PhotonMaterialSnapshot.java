package elgatopro300.bbsphoton.client.render.photon;

import java.util.List;

import elgatopro300.bbsphoton.forms.PhotonMaterialDescriptor;

/**
 * What the catalog found in an effect's materials: the variables that can become keyed entries, and the
 * ones it saw but cannot expose (a gradient or curve variable, a material type without an editable value,
 * a graph that failed to compile...), so the editor can say why they are missing.
 */
public record PhotonMaterialSnapshot(List<PhotonMaterialDescriptor> descriptors, List<Unsupported> unsupported)
{
    public static final PhotonMaterialSnapshot EMPTY = new PhotonMaterialSnapshot(List.of(), List.of());

    public PhotonMaterialSnapshot
    {
        descriptors = List.copyOf(descriptors);
        unsupported = List.copyOf(unsupported);
    }

    /**
     * @param target       UUID of the FX object that owns the material slot
     * @param objectName   display name of that object
     * @param slot         index of the material in the object's renderer material list
     * @param materialType Photon material type id
     * @param variable     the variable left out, or empty when the whole material is
     * @param reason       short machine-readable reason, such as {@code gradient}, {@code curve},
     *                     {@code graph_unavailable} or {@code material_type}
     */
    public record Unsupported(String target, String objectName, int slot, String materialType, String variable, String reason)
    {}
}
