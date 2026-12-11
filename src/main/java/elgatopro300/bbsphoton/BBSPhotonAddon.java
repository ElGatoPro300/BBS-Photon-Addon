package elgatopro300.bbsphoton;

import mchorse.bbs_mod.api.BBSAddonMod;
import mchorse.bbs_mod.api.Subscribe;
import mchorse.bbs_mod.api.events.RegisterFormsEvent;
import mchorse.bbs_mod.api.events.RegisterSourcePacksEvent;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.resources.packs.InternalAssetsSourcePack;

import elgatopro300.bbsphoton.forms.PhotonForm;

public class BBSPhotonAddon implements BBSAddonMod
{
    /* CML 3.0-beta-12 renumbered BBSApi.VERSION back to 1 (it was 2 up to beta-11); asking for 2 makes AddonLoader
     * reject this addon on beta-12, so no form, renderer or editor is registered. 1 is accepted by every CML host */
    @Override
    public int requiredApiVersion()
    {
        return 1;
    }

    @Subscribe
    public void registerForms(RegisterFormsEvent event)
    {
        event.register(Link.create("bbs:photon"), PhotonForm.class);
    }

    @Subscribe
    public void registerResources(RegisterSourcePacksEvent event)
    {
        event.register(new InternalAssetsSourcePack("bbs_photon", "assets/bbs_photon", BBSPhotonAddon.class));
    }
}
