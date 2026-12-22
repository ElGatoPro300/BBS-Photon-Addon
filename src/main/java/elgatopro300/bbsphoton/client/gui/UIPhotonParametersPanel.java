package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;

import elgatopro300.bbsphoton.forms.PhotonBinding;

/** The properties of the objects of the effect that the form changes. */
public class UIPhotonParametersPanel extends UIPhotonBindingsPanel
{
    public UIPhotonParametersPanel(UIForm editor)
    {
        super(editor, "parameters");
    }

    @Override
    protected void build()
    {
        PhotonObjectNames names = new PhotonObjectNames(this.form.photon_fx.get());

        this.addButton(key("new_parameter"), this.form.parameters::append);

        for (PhotonBinding entry : this.form.parameters.getList())
        {
            String target = entry.target.get();
            String property = names.property(target, entry.property.get());
            UIElement fields = this.bindingGroup(this.form.parameters, entry, PhotonObjectNames.join(names.object(target), property));

            this.field(fields, key("object"), this.objectPicker(names, entry.target, () -> entry.property.set("")));

            if (!target.isBlank())
            {
                this.property(fields, entry, property, names.properties(target));
            }
        }
    }
}
