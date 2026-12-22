package elgatopro300.bbsphoton.mixin.photon;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.Emitter;
import elgatopro300.bbsphoton.client.render.photon.FrozenEffects;

/** Draws the emitters of frozen effects at the start of the tick: on this version each emitter is given the part of the tick on its own. */
@Mixin(value = Emitter.class, remap = false)
public abstract class FrozenDrawMixin
{
    @ModifyVariable(method = "extractBatches", at = @At("HEAD"), argsOnly = true)
    private float bbsPhoton$drawFrozen(float partialTicks)
    {
        return FrozenEffects.isFrozen((IFXObject) (Object) this) ? 0F : partialTicks;
    }
}
