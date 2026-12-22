package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIStringKeyframeFactory;
import mchorse.bbs_mod.ui.framework.elements.input.text.UITextbox;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIListOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.utils.keyframes.Keyframe;

import java.util.List;
import java.util.function.Supplier;

/** A text key with a button that picks the value from a list, as the form panel does for the same value. */
public class UIPhotonPickerKeyframeFactory extends UIStringKeyframeFactory
{
    public UIPhotonPickerKeyframeFactory(Keyframe<String> keyframe, UIKeyframes editor, IKey button, IKey title, Supplier<List<String>> choices)
    {
        super(keyframe, editor);

        UIButton pick = new UIButton(button, (b) ->
        {
            UIListOverlayPanel panel = new UIListOverlayPanel(title, (str) ->
            {
                this.editor.getGraph().setValue(str, true);

                /* Update the text field if found */
                for (Object child : this.scroll.getChildren())
                {
                    if (child instanceof UITextbox)
                    {
                        ((UITextbox) child).setText(str);
                    }
                }
            });

            panel.addValues(choices.get());
            panel.setValue(keyframe.getValue());
            UIOverlay.addOverlay(this.getContext(), panel, 0.5F, 0.7F);
        });

        this.scroll.add(pick);
    }
}
