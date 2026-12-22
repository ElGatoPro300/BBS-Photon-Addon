package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.input.UIPropTransform;

import java.util.ArrayList;
import java.util.List;

import elgatopro300.bbsphoton.forms.PhotonAnchor;

/** The objects of the effect that follow a part of the model. */
public class UIPhotonAnchorsPanel extends UIPhotonOptionsPanel
{
    public UIPhotonAnchorsPanel(UIForm editor)
    {
        super(editor, "anchors");
    }

    @Override
    protected void build()
    {
        PhotonObjectNames names = new PhotonObjectNames(this.form.photon_fx.get());

        this.addButton(key("new_anchor"), this.form.anchors::append);

        for (PhotonAnchor entry : this.form.anchors.getList())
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
