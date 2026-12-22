package elgatopro300.bbsphoton.mixin.photon;

import net.minecraft.client.Camera;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.renderpipeline.PhotonFXRenderPass;
import com.lowdragmc.photon.client.gameobject.emitter.renderpipeline.RenderPassPipeline;
import com.lowdragmc.photon.client.gameobject.particle.BeamParticle;
import com.lowdragmc.photon.client.gameobject.particle.IParticle;
import com.lowdragmc.photon.client.gameobject.particle.TileParticle;
import com.lowdragmc.photon.client.gameobject.particle.TrailParticle;
import com.lowdragmc.photon.client.gameobject.particle.aratrail.AraTrailParticle;
import elgatopro300.bbsphoton.client.render.photon.FrozenEffects;

/** Draws the particles of frozen effects at the start of the tick. Photon draws those of every effect with the same pass at once, so they are set apart. */
@Mixin(value = RenderPassPipeline.class, remap = false)
public abstract class FrozenDrawMixin
{
    @Unique
    private static IFXObject bbsPhoton$emitter(IParticle particle)
    {
        if (particle instanceof TileParticle tile)
        {
            return tile.getEmitter();
        }
        else if (particle instanceof TrailParticle trail)
        {
            return trail.getEmitter();
        }
        else if (particle instanceof BeamParticle beam)
        {
            return beam.getEmitter();
        }

        return particle instanceof AraTrailParticle trail ? trail.emitter : null;
    }

    @Unique
    private static List<IParticle> bbsPhoton$select(Collection<IParticle> particles, boolean frozen)
    {
        List<IParticle> selected = new ArrayList<>();

        for (IParticle particle : particles)
        {
            if (FrozenEffects.isFrozen(bbsPhoton$emitter(particle)) == frozen)
            {
                selected.add(particle);
            }
        }

        return selected;
    }

    @WrapOperation(method = "renderQueuedPasses", at = @At(value = "INVOKE",
        target = "Lcom/lowdragmc/photon/client/gameobject/emitter/renderpipeline/PhotonFXRenderPass;drawParticles(Lcom/lowdragmc/photon/client/gameobject/emitter/renderpipeline/RenderPassPipeline;Ljava/util/Collection;Lnet/minecraft/client/Camera;F)Z"))
    private boolean bbsPhoton$drawFrozen(PhotonFXRenderPass pass, RenderPassPipeline pipeline, Collection<IParticle> particles, Camera camera,
        float partialTicks, Operation<Boolean> original)
    {
        List<IParticle> live = bbsPhoton$select(particles, false);

        if (live.size() == particles.size())
        {
            return original.call(pass, pipeline, particles, camera, partialTicks);
        }

        boolean drawn = !live.isEmpty() && original.call(pass, pipeline, live, camera, partialTicks);

        return original.call(pass, pipeline, bbsPhoton$select(particles, true), camera, 0F) || drawn;
    }
}
