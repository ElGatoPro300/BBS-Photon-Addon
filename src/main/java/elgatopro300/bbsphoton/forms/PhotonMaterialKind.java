package elgatopro300.bbsphoton.forms;

import java.util.List;

/**
 * The shape of one material variable, and so which Values (and tracks) its entry holds. Stored by name in
 * the entry, so the order of the constants is free to change.
 */
public enum PhotonMaterialKind
{
    FLOAT(List.of("x"), false),
    INT(List.of("integer"), false),
    BOOL(List.of("flag"), false),
    VEC2(List.of("x", "y"), false),
    VEC3(List.of("x", "y", "z"), false),
    VEC4(List.of("x", "y", "z", "w"), false),
    COLOR(List.of("color"), false),
    HDR_COLOR(List.of("color", "intensity"), false),
    TEXTURE(List.of("texture"), true);

    /** The ids of the Values an entry of this kind holds, in track order. */
    public final List<String> components;

    /** Whether the value is a text (a texture location) rather than numbers. */
    public final boolean text;

    public static PhotonMaterialKind parse(String name)
    {
        for (PhotonMaterialKind kind : values())
        {
            if (kind.name().equals(name))
            {
                return kind;
            }
        }

        return null;
    }

    PhotonMaterialKind(List<String> components, boolean text)
    {
        this.components = components;
        this.text = text;
    }
}
