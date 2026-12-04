package elgatopro300.bbsphoton.client.render.photon;

import java.util.List;

import com.lowdragmc.photon.client.fx.FXRuntime;
import elgatopro300.bbsphoton.forms.PhotonMaterialEntry;

/**
 * Material overrides for the 26.1.2 target. Photon's material API on this line has not been checked yet,
 * so nothing is overridden here; the 1.21.1 adapter holds the implementation to port.
 */
final class NativePhotonMaterialRuntime
{
    void apply(FXRuntime runtime, List<PhotonMaterialEntry> entries, float filmTicks)
    {}

    void clear()
    {}

    List<String> diagnostics()
    {
        return List.of();
    }
}
