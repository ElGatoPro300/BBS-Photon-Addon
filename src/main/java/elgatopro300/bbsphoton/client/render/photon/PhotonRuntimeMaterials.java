package elgatopro300.bbsphoton.client.render.photon;

import java.util.List;

import com.lowdragmc.photon.client.fx.FXRuntime;
import elgatopro300.bbsphoton.forms.PhotonMaterialEntry;

/**
 * Applies a Photon form's enabled material entries to its running effect, per instance, and draws the
 * overridden materials at the instance's time. Owned by {@link PhotonRuntimeController}; the
 * Photon-version-specific work lives in the platform adapter {@code NativePhotonMaterialRuntime}.
 */
public final class PhotonRuntimeMaterials
{
    private final NativePhotonMaterialRuntime runtime = new NativePhotonMaterialRuntime();

    /**
     * @param filmTicks the film time of the instance in ticks (film sync on and sampled), or not finite to
     *                  draw at each emitter's own age
     */
    public void apply(FXRuntime runtime, List<PhotonMaterialEntry> entries, float filmTicks)
    {
        this.runtime.apply(runtime, entries, filmTicks);
    }

    /** Clear every material slot this instance overrode and forget the copies. */
    public void clear()
    {
        this.runtime.clear();
    }

    public List<String> diagnostics()
    {
        return this.runtime.diagnostics();
    }
}
