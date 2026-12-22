package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.world.level.Level;

import com.lowdragmc.photon.client.FXSceneOptions;
import com.lowdragmc.photon.client.PhotonParticleManager;
import com.lowdragmc.photon.client.fx.FXRuntime;

/** Where the emitters of an effect live (26.1). Nothing is moved by hand there yet: see the 1.21.1 adapter for what it is for. */
final class NativeParticleHosts
{
    private NativeParticleHosts()
    {}

    static PhotonParticleManager createManager(FXSceneOptions options)
    {
        return new PhotonParticleManager(options);
    }

    static void flush(Level level, FXRuntime runtime)
    {}
}
