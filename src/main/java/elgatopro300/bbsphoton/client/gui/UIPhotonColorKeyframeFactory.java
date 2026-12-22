package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.ui.framework.elements.input.UIColor;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIKeyframeFactory;
import mchorse.bbs_mod.utils.keyframes.Keyframe;

/**
 * The colour picker for a colour key of a Photon form. The colours of the form (a binding, a material variable) are
 * stored as an ARGB integer, which the host edits as a number unless the track says otherwise.
 */
public class UIPhotonColorKeyframeFactory extends UIKeyframeFactory<Integer>
{
    public UIPhotonColorKeyframeFactory(Keyframe<Integer> keyframe, UIKeyframes editor)
    {
        super(keyframe, editor);

        UIColor color = new UIColor((value) -> this.setValue(value));

        color.setColor(keyframe.getValue());
        color.withAlpha();
        this.scroll.add(color);
    }
}
