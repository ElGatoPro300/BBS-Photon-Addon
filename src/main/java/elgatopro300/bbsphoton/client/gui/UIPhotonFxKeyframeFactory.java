package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.utils.keyframes.Keyframe;

public class UIPhotonFxKeyframeFactory extends UIPhotonPickerKeyframeFactory
{
    public UIPhotonFxKeyframeFactory(Keyframe<String> keyframe, UIKeyframes editor)
    {
        super(keyframe, editor, L10n.lang("bbs_photon.ui.pick_effect"), L10n.lang("bbs_photon.ui.select_effect"), PhotonFxDiscovery::listEffectIds);
    }
}
