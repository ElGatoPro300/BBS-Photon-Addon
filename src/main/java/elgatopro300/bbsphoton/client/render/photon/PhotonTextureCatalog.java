package elgatopro300.bbsphoton.client.render.photon;

import java.util.List;

/**
 * The texture locations a material variable can point at: every {@code .png} under {@code textures/} in
 * the loaded resources (mods, resource packs and LDLib2's asset folder, where Photon's own textures live),
 * as {@code namespace:textures/...png}, the form Photon's texture and shader graph materials store.
 */
public final class PhotonTextureCatalog
{
    private PhotonTextureCatalog()
    {}

    public static List<String> list()
    {
        return NativePhotonTextures.list();
    }
}
