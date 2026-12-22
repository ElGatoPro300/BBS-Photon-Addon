package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormCategories;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;

import elgatopro300.bbsphoton.client.render.photon.PhotonPreviewClocks;
import elgatopro300.bbsphoton.forms.PhotonForm;

/** Host-specific section construction, preserving labels and control bindings. */
public final class HostSections
{
    public static ValueBoolean visible(FormCategories categories, String id)
    {
        return categories.preferences.visible(id);
    }

    public static UISection create(IKey title, String id, UIElement... fields)
    {
        UISection section = new UISection(title);
        section.fields.add(fields);
        return section;
    }

    /** A section that is folded until the user opens it. */
    public static UISection createFolded(IKey title, String id)
    {
        UISection section = create(title, id);

        section.setExpanded(false);

        return section;
    }

    /** This host has no preview clock in its form editor: the controls are the ones of the addon, on a clock of the addon. */
    public static PreviewClock previewClock()
    {
        PhotonClockControls controls = new PhotonClockControls();
        UISection section = create(L10n.lang("bbs_photon.ui.preview_time"), "bbs_photon.preview_time", controls);

        return new PreviewClock()
        {
            @Override
            public UIElement element()
            {
                return section;
            }

            @Override
            public void bind(UIForm<?> editor, PhotonForm form)
            {
                /* The first panel to be bound makes the clock, playing, so that the effect plays as the editor opens */
                controls.setClock(form == null ? null : PhotonPreviewClocks.ensure(form));
            }
        };
    }

    /** The section of the controls of the preview clock and how it is bound to the form that is open. */
    public interface PreviewClock
    {
        UIElement element();

        void bind(UIForm<?> editor, PhotonForm form);
    }
}
