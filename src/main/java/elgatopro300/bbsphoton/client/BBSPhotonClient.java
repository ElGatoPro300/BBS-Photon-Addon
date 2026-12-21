package elgatopro300.bbsphoton.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import java.util.ArrayList;
import java.util.List;

import elgatopro300.bbsphoton.client.render.PhotonFormRenderer;
import elgatopro300.bbsphoton.client.render.photon.PhotonEditorScene;

/** Owns client callbacks; BBS feature registration belongs to the addon events. */
public final class BBSPhotonClient
{
    public void initialize()
    {
        ClientTickEvents.START_CLIENT_TICK.register(client ->
        {
            for (PhotonFormRenderer renderer : this.activeRenderers())
            {
                renderer.onClientTickStart();
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client ->
        {
            if (client.level == null)
            {
                this.stopEffects();
                return;
            }

            /* Photon's engine tick of the editor scene comes first, as in the world, so that what the renderers
             * do after it (the paused runtimes) is the last word of the tick */
            PhotonEditorScene.tickAll();

            for (PhotonFormRenderer renderer : this.activeRenderers())
            {
                renderer.onClientTickEnd();
                renderer.checkCleanup();
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> this.stopEffects());
    }

    public void stopEffects()
    {
        PhotonEditorScene.dispose();

        for (PhotonFormRenderer renderer : this.activeRenderers())
        {
            renderer.stopCurrentEffect();
        }
    }

    private List<PhotonFormRenderer> activeRenderers()
    {
        synchronized (PhotonFormRenderer.activeRenderers)
        {
            return new ArrayList<>(PhotonFormRenderer.activeRenderers);
        }
    }
}
