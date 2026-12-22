package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.input.UIPropTransform;
import mchorse.bbs_mod.ui.utils.UI;

import java.util.ArrayList;
import java.util.List;

import elgatopro300.bbsphoton.forms.PhotonAnchor;
import elgatopro300.bbsphoton.forms.PhotonBinding;

/** What the form changes of the objects of the effect: their properties (parameters) and the part of the model they follow (anchors). */
public class UIPhotonObjectsPanel extends UIPhotonBindingsPanel
{
    public UIPhotonObjectsPanel(UIForm editor)
    {
        super(editor, "objects");
    }

    @Override
    protected void build()
    {
        PhotonObjectNames names = new PhotonObjectNames(this.form.photon_fx.get());

        this.addButtons();
        this.parameters(names);
        this.anchors(names);
    }

    /** The entries need an effect whose objects can be chosen. */
    private void addButtons()
    {
        boolean hasEffect = !this.form.photon_fx.get().isBlank();
        UIButton parameter = this.addButton("new_parameter", this.form.parameters::append);
        UIButton anchor = this.addButton("new_anchor", this.form.anchors::append);

        if (!hasEffect)
        {
            this.options.add(help(L10n.lang("bbs_photon.materials.no_effect")));
        }

        parameter.setEnabled(hasEffect);
        anchor.setEnabled(hasEffect);
        this.options.add(UI.row(parameter, anchor));
    }

    private UIButton addButton(String label, Runnable append)
    {
        UIButton button = new UIButton(key(label), b ->
        {
            append.run();
            this.rebuild();
        });

        button.tooltip(key(label + "_help"));

        return button;
    }

    private void parameters(PhotonObjectNames names)
    {
        List<PhotonBinding> entries = this.form.parameters.getList();

        if (!entries.isEmpty())
        {
            this.options.add(UI.label(key("parameters")));
        }

        for (PhotonBinding entry : entries)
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

    private void anchors(PhotonObjectNames names)
    {
        List<PhotonAnchor> entries = this.form.anchors.getList();

        if (!entries.isEmpty())
        {
            this.options.add(UI.label(key("anchors")));
        }

        for (PhotonAnchor entry : entries)
        {
            String title = PhotonObjectNames.join(names.object(entry.target.get()), entry.attachment.get());
            UIElement fields = this.group(entry.target.get().isBlank() ? key("new_anchor") : IKey.constant(title), "anchor." + entry.getId());
            UIPropTransform transform = new UIPropTransform().callbacks(() -> entry.offset);

            transform.setTransform(entry.offset.get());

            fields.add(this.entryHeader(this.form.anchors, entry, entry.enabled));
            this.field(fields, key("object"), this.objectPicker(names, entry.target, () -> {}));
            this.field(fields, key("attachment"), this.picker(entry.attachment.get(), key("pick_attachment"), () -> this.pickAttachment(entry)));
            fields.add(transform);
        }
    }

    private void pickAttachment(PhotonAnchor entry)
    {
        List<String> names = new ArrayList<>(FormUtilsClient.getRenderer(FormUtils.getRoot(this.form))
            .collectMatrices(HostEditorAccess.entity(this.editor), 0F).keySet());

        names.sort(String::compareToIgnoreCase);
        this.choose(key("pick_attachment"), names, entry.attachment.get(), name ->
        {
            entry.attachment.set(name);
            this.rebuild();
        });
    }
}
