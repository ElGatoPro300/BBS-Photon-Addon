package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormCategories;
import mchorse.bbs_mod.forms.categories.FormCategory;
import mchorse.bbs_mod.forms.sections.FormSection;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.UIKeys;

import java.util.List;

import elgatopro300.bbsphoton.forms.PhotonForm;

/** Rebuilds the Photon palette entry whenever BBS rebuilds its form sections. */
public final class PhotonFormSection extends FormSection
{
    private List<FormCategory> categories = List.of();

    public PhotonFormSection(FormCategories parent)
    {
        super(parent);
    }

    public IKey getTitle()
    {
        return L10n.lang("bbs_photon.ui.panel_title");
    }

    @Override
    public void initiate()
    {
        for (FormCategory category : this.parent.getAllCategories())
        {
            if (UIKeys.FORMS_CATEGORIES_EXTRA.equals(category.title))
            {
                boolean exists = category.getForms().stream().anyMatch(entry -> entry instanceof PhotonForm);

                if (!exists)
                {
                    category.addForm(new PhotonForm());
                }

                this.categories = List.of();
                return;
            }
        }

        FormCategory category = new FormCategory(this.getTitle(), HostSections.visible(this.parent, "bbs_photon"));
        category.addForm(new PhotonForm());
        this.categories = List.of(category);
    }

    @Override
    public List<FormCategory> getCategories()
    {
        return this.categories;
    }
}
