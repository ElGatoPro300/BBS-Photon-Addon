package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.base.BaseValueNumber;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.input.UIColor;

import java.util.ArrayList;
import java.util.List;

import elgatopro300.bbsphoton.client.render.photon.PhotonBindingValues;
import elgatopro300.bbsphoton.client.render.photon.PhotonObjectCatalog;
import elgatopro300.bbsphoton.forms.PhotonBinding;
import elgatopro300.bbsphoton.forms.PhotonColors;
import elgatopro300.bbsphoton.forms.PhotonValueList;

/** A tab with a list of bindings, each one a property and the value it is given: of an object of the effect, or of the screen filter. */
public abstract class UIPhotonBindingsPanel extends UIPhotonOptionsPanel
{
    public UIPhotonBindingsPanel(UIForm editor, String section)
    {
        super(editor, section);
    }

    /** The section of a binding, up to its property; the caller adds what goes before it. */
    protected UIElement bindingGroup(PhotonValueList<PhotonBinding> entries, PhotonBinding entry, String title)
    {
        IKey label = title.isEmpty() ? key("new_parameter") : IKey.constant(title);
        UIElement fields = this.group(label, entries.getId() + "." + entry.getId());

        fields.add(this.entryHeader(entries, entry, entry.enabled));

        return fields;
    }

    protected void property(UIElement fields, PhotonBinding entry, String current, List<PhotonObjectCatalog.PropertyInfo> properties)
    {
        this.field(fields, key("property"), this.picker(current, key("pick_property"), () ->
        {
            List<String> labels = properties.stream().map(PhotonObjectCatalog.PropertyInfo::label).toList();

            this.choose(key("pick_property"), labels, current, label ->
            {
                int index = labels.indexOf(label);

                if (index >= 0)
                {
                    this.setProperty(entry, properties.get(index));
                    this.rebuild();
                }
            });
        }));

        if (!entry.property.get().isBlank())
        {
            this.values(fields, entry);
        }
    }

    private void setProperty(PhotonBinding entry, PhotonObjectCatalog.PropertyInfo property)
    {
        if (property.path().equals(entry.property.get()))
        {
            return;
        }

        entry.property.set(property.path());
        entry.kind.set(property.kind());
        /* It starts as the effect has it, so choosing a property changes nothing until its value is edited */
        PhotonBindingValues.fill(entry, property.value());
    }

    private void values(UIElement fields, PhotonBinding entry)
    {
        switch (entry.kind.get())
        {
            case "BOOL" -> fields.add(this.toggle(key("value"), entry.flag, () -> {}));
            case "INT" -> this.numbers(fields, List.of(entry.integer), () -> {});
            case "COLOR" ->
            {
                UIColor color = new UIColor(value -> PhotonColors.set(entry.color, value)).withAlpha();

                color.setColor(PhotonColors.get(entry.color));
                this.field(fields, key("value"), color);
            }
            default ->
            {
                List<BaseValueNumber<?>> numbers = new ArrayList<>();

                for (BaseValueNumber<?> number : List.of(entry.x, entry.y, entry.z, entry.w))
                {
                    if (entry.hasTrack(number.getId()))
                    {
                        numbers.add(number);
                    }
                }

                this.numbers(fields, numbers, () -> {});
            }
        }
    }
}
