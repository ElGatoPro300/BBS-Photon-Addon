package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormCategories;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.modifiers.ui.stack.UIModifierPreviewControls;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;

import elgatopro300.bbsphoton.forms.PhotonForm;

/** Host-specific section construction, preserving labels and control bindings. */
public final class HostSections
{
    public static ValueBoolean visible(FormCategories categories, String id)
    {
        return categories.visibility.get(id);
    }

    public static UISection create(IKey title, String id, UIElement... fields)
    {
        return new UISection(title, fields).stateId(id);
    }

    /** A section that is folded until the user opens it. */
    public static UISection createFolded(IKey title, String id)
    {
        return create(title, id).fallbackExpanded(false);
    }

    /** The preview clock section of this host, or {@code null} where the host has no such clock. */
    public static PreviewClock previewClock()
    {
        UIModifierPreviewControls controls = new UIModifierPreviewControls();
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
                controls.setClock(editor.editor == null ? null : editor.editor.getPreviewClock());
                section.setVisible(controls.hasClock());
            }
        };
    }

    /** The section of the controls of the preview clock and how it is bound to the editor that is open. */
    public interface PreviewClock
    {
        UIElement element();

        void bind(UIForm<?> editor, PhotonForm form);
    }
}
