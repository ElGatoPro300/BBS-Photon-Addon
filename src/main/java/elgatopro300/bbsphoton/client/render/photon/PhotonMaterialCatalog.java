package elgatopro300.bbsphoton.client.render.photon;

/**
 * Lists the editable variables of every material of an effect, read from the <b>authored</b> effect
 * (nothing is emitted, no runtime is created or modified). The Photon-version-specific reading lives in
 * the platform adapter {@code NativePhotonMaterials}. Client / render thread only: compiling a shader
 * graph to read its variables needs the render thread.
 */
public final class PhotonMaterialCatalog
{
    private PhotonMaterialCatalog()
    {}

    public static PhotonMaterialSnapshot inspect(String effectId)
    {
        if (effectId == null || effectId.isBlank())
        {
            return PhotonMaterialSnapshot.EMPTY;
        }

        return NativePhotonMaterials.inspect(effectId);
    }
}
