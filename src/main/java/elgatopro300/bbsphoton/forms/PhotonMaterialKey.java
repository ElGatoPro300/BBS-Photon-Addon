package elgatopro300.bbsphoton.forms;

import java.util.Objects;

/**
 * Identity of a material entry: the FX object, the material slot, the material type, the variable and its
 * kind. A variable whose type changes in Photon gets a new key, so its old entry becomes an orphan instead
 * of being fed a value of the wrong shape.
 */
public record PhotonMaterialKey(String target, int slot, String materialType, String variable, PhotonMaterialKind kind)
{
    public PhotonMaterialKey
    {
        Objects.requireNonNull(target, "Target");
        Objects.requireNonNull(variable, "Variable");
        materialType = materialType == null ? "" : materialType;
    }
}
