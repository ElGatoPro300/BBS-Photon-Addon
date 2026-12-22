package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;

import elgatopro300.bbsphoton.forms.PhotonForm;

/**
 * The controls of the preview clock of the form editor (play, restart, scrub, tick) at the top of a Photon panel, on the
 * same clock as the General and modifiers tabs. Where the host has no such clock the section does not exist and every
 * call does nothing.
 */
public final class PreviewClockSection
{
    private final HostSections.PreviewClock clock = HostSections.previewClock();

    /** Puts the controls first in the options of a panel; call it again after the options were emptied. */
    public void addTo(UIElement options)
    {
        if (this.clock != null)
        {
            options.add(this.clock.element());
        }
    }

    /** The clock of the editor is a new one every time a form is opened, so the controls are bound again. */
    public void bind(UIForm<?> editor, PhotonForm form)
    {
        if (this.clock != null)
        {
            this.clock.bind(editor, form);
        }
    }
}
