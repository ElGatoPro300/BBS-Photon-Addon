package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import elgatopro300.bbsphoton.forms.PhotonForm;

public class UIPhotonForm extends UIForm<PhotonForm>
{
    public UIPhotonForm()
    {
        super();
        
        this.defaultPanel = new UIPhotonFormPanel(this);
        this.registerPanel(this.defaultPanel, L10n.lang("bbs_photon.ui.panel_title"), Icons.PARTICLE);
        this.registerPanel(new UIPhotonRuntimePanel(this, "parameters"), L10n.lang("bbs_photon.runtime.parameters"), Icons.GEAR);
        this.registerPanel(new UIPhotonMaterialsPanel(this), L10n.lang("bbs_photon.materials.title"), Icons.MATERIAL);
        this.registerPanel(new UIPhotonRuntimePanel(this, "playback"), L10n.lang("bbs_photon.runtime.playback"), Icons.PLAY);
        this.registerPanel(new UIPhotonRuntimePanel(this, "anchors"), L10n.lang("bbs_photon.runtime.anchors"), Icons.LINK);
        this.registerPanel(new UIPhotonRuntimePanel(this, "post"), L10n.lang("bbs_photon.runtime.post"), Icons.FILTER);
        this.registerDefaultPanels();
    }
}
