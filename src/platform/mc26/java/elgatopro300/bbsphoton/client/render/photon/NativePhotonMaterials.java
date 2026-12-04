package elgatopro300.bbsphoton.client.render.photon;

/**
 * Material catalog for the 26.1.2 target. Photon's material API on this line has not been checked yet,
 * so no variable is exposed here; the 1.21.1 adapter holds the implementation to port.
 */
final class NativePhotonMaterials
{
    private NativePhotonMaterials()
    {}

    static PhotonMaterialSnapshot inspect(String effectId)
    {
        return PhotonMaterialSnapshot.EMPTY;
    }
}
