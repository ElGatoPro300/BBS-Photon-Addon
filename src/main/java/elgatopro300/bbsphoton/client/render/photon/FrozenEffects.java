package elgatopro300.bbsphoton.client.render.photon;

import java.util.function.BooleanSupplier;

import com.lowdragmc.photon.client.gameobject.IFXObject;

/**
 * Whether an object belongs to an effect that is frozen, and so has to be drawn without the part of the tick the game is at: the width of a
 * beam, the fading of a trail or the size of a particle are worked out for that part, and it goes on while the effect is stopped. Photon does
 * the same for its lights and Ara trails, by the speed of the object, which is no use here: with film sync that speed is zero during the
 * playback too.
 */
public final class FrozenEffects
{
    private FrozenEffects()
    {}

    public static boolean isFrozen(IFXObject object)
    {
        return object != null && object.getEffectExecutor() instanceof BooleanSupplier frozen && frozen.getAsBoolean();
    }
}
