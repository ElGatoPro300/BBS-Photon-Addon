package elgatopro300.bbsphoton.client;

import mchorse.bbs_mod.api.AddonContext;
import mchorse.bbs_mod.api.Subscribe;
import mchorse.bbs_mod.api.client.events.RegisterFormSectionsEvent;
import mchorse.bbs_mod.api.client.events.RegisterTrackPresentationEvent;
import mchorse.bbs_mod.api.replays.TrackPresentation;

import elgatopro300.bbsphoton.forms.PhotonForm;

public class BBSPhotonClientAddon extends PhotonClientRegistration
{
    /* CML 3.0-beta-12 renumbered BBSApi.VERSION back to 1 (it was 2 up to beta-11); asking for 2 makes AddonLoader
     * reject this addon on beta-12, so no form, renderer or editor is registered. 1 is accepted by every CML host */
    @Override
    public int requiredApiVersion()
    {
        return 1;
    }

    @Override
    public void initialize(AddonContext context)
    {
        this.initializeClient();
    }

    @Override
    public void shutdown(AddonContext context)
    {
        this.shutdownClient();
    }

    @Subscribe
    public void registerSections(RegisterFormSectionsEvent event)
    {
        event.registerExtraForm(PhotonForm::new);
    }

    @Subscribe
    public void registerTracks(RegisterTrackPresentationEvent event)
    {
        event.register(new TrackPresentation("photon_fx", "bbs.keyframe.photon_fx", 0xFF00B2,
            "bbs_photon:properties", "bbs_photon.ui.panel_title", "", 0));
    }

}
