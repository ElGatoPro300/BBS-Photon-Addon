package elgatopro300.bbsphoton.forms;

import java.util.Objects;

/**
 * One editable variable of one material slot, as the catalog of an effect describes it: where it is (the
 * FX object and its renderer material slot), how to show it, its shape and its authored value. Plain data,
 * built by the Photon adapter and merged into a form by {@link PhotonMaterialSync}.
 *
 * @param target        UUID of the FX object (emitter) that owns the material slot
 * @param objectName    display name of that object (user data, shown as written)
 * @param slot          index of the material in the object's renderer material list
 * @param materialType  Photon material type id, such as {@code shader_graph} or {@code texture}
 * @param materialLabel display label of the material (graph or texture name, user data)
 * @param variable      variable name (the graph variable, the uniform, or the material field)
 * @param authored      authored value, also used as the entry's starting value
 */
public record PhotonMaterialDescriptor(String target, String objectName, int slot, String materialType,
    String materialLabel, String variable, PhotonMaterialValue authored)
{
    public PhotonMaterialDescriptor
    {
        Objects.requireNonNull(target, "Target");
        Objects.requireNonNull(variable, "Variable");
        Objects.requireNonNull(authored, "Authored value");
        objectName = objectName == null ? "" : objectName;
        materialType = materialType == null ? "" : materialType;
        materialLabel = materialLabel == null ? "" : materialLabel;
    }

    public PhotonMaterialKind kind()
    {
        return this.authored.kind();
    }

    public PhotonMaterialKey key()
    {
        return new PhotonMaterialKey(this.target, this.slot, this.materialType, this.variable, this.kind());
    }
}
