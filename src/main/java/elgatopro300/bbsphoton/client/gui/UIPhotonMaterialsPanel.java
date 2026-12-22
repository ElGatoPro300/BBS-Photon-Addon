package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.base.BaseValueNumber;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UIColor;
import mchorse.bbs_mod.ui.framework.elements.input.text.UITextbox;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import elgatopro300.bbsphoton.client.render.photon.PhotonMaterialCatalog;
import elgatopro300.bbsphoton.client.render.photon.PhotonMaterialSnapshot;
import elgatopro300.bbsphoton.client.render.photon.PhotonTextureCatalog;
import elgatopro300.bbsphoton.forms.PhotonColors;
import elgatopro300.bbsphoton.forms.PhotonMaterialDescriptor;
import elgatopro300.bbsphoton.forms.PhotonMaterialEntry;
import elgatopro300.bbsphoton.forms.PhotonMaterialKey;
import elgatopro300.bbsphoton.forms.PhotonMaterialSync;

/**
 * The Materials panel: every editable variable of every material of the form's effect, one section per
 * material slot. Building the panel merges the effect's catalog into the form's entries; nothing is
 * removed, and the base panel builds it again when the effect may have changed. Editing a value enables its entry, so the instance draws it at once.
 */
public class UIPhotonMaterialsPanel extends UIPhotonOptionsPanel
{
    public UIPhotonMaterialsPanel(UIForm editor)
    {
        super(editor, "materials");
    }

    private static IKey materialKey(String key)
    {
        return L10n.lang("bbs_photon.materials." + key);
    }

    @Override
    protected void build()
    {
        String effect = this.form.photon_fx.get();

        if (effect.isBlank())
        {
            this.options.add(help(materialKey("no_effect")));

            return;
        }

        PhotonMaterialSnapshot snapshot = PhotonMaterialCatalog.inspect(effect);

        if (snapshot.descriptors().isEmpty() && snapshot.unsupported().isEmpty())
        {
            /* An effect that failed to load (or a target without a catalog) lists nothing: syncing then would
             * turn every saved entry into an orphan the user could delete, so the entries are left alone */
            this.options.add(help(materialKey("empty")));

            return;
        }

        PhotonMaterialSync.Result result = PhotonMaterialSync.sync(this.form.materials, snapshot.descriptors());
        Map<PhotonMaterialKey, PhotonMaterialEntry> entries = PhotonMaterialSync.index(this.form.materials.getList());

        this.materials(snapshot.descriptors(), entries);
        this.unsupported(snapshot.unsupported());
        this.orphans(result.orphans());
    }

    /** One section per material slot, in catalog order, with a row per variable. */
    private void materials(List<PhotonMaterialDescriptor> descriptors, Map<PhotonMaterialKey, PhotonMaterialEntry> entries)
    {
        Map<String, UIElement> sections = new HashMap<>();

        for (PhotonMaterialDescriptor descriptor : descriptors)
        {
            PhotonMaterialEntry entry = entries.get(descriptor.key());

            if (entry == null)
            {
                continue;
            }

            String id = descriptor.target() + "." + descriptor.slot();
            UIElement fields = sections.computeIfAbsent(id, key -> this.group(materialKey("slot")
                .format(descriptor.objectName(), descriptor.slot() + 1, descriptor.materialLabel()), key));

            this.row(fields, entry, descriptor);
        }
    }

    private void row(UIElement fields, PhotonMaterialEntry entry, PhotonMaterialDescriptor descriptor)
    {
        UIToggle enabled = this.toggle(IKey.constant(descriptor.variable()), entry.enabled, () -> {});
        UIIcon reset = new UIIcon(Icons.REFRESH, button ->
        {
            entry.setValue(descriptor.authored());
            entry.enabled.set(false);
            this.rebuild();
        });
        Runnable enable = () ->
        {
            if (!entry.enabled.get())
            {
                entry.enabled.set(true);
                enabled.setValue(true);
            }
        };

        enabled.tooltip(key("enabled"));
        reset.tooltip(materialKey("reset"));
        fields.add(UI.row(enabled, reset));
        this.editors(fields, entry, descriptor, enable);
    }

    /** The editors of an entry's typed Values; any edit enables the entry. */
    private void editors(UIElement fields, PhotonMaterialEntry entry, PhotonMaterialDescriptor descriptor, Runnable enable)
    {
        List<BaseValueNumber<?>> numbers = new ArrayList<>();

        for (BaseValue component : entry.getComponents())
        {
            String id = component.getId();

            if (component instanceof ValueBoolean flag)
            {
                fields.add(this.toggle(key("value"), flag, enable));
            }
            else if ("color".equals(id) && PhotonColors.is(component))
            {
                UIColor control = new UIColor(value ->
                {
                    PhotonColors.set(component, value);
                    enable.run();
                }).withAlpha();

                control.setColor(PhotonColors.get(component));
                this.field(fields, key("value"), control);
            }
            else if (component instanceof ValueString text)
            {
                this.texture(fields, text, descriptor, enable);
            }
            else if ("intensity".equals(id) && component instanceof BaseValueNumber<?> number)
            {
                this.field(fields, materialKey("intensity"), this.trackpad(number, enable));
            }
            else if (component instanceof BaseValueNumber<?> number)
            {
                numbers.add(number);
            }
        }

        if (!numbers.isEmpty())
        {
            this.numbers(fields, numbers, enable);
        }
    }

    private void texture(UIElement fields, ValueString text, PhotonMaterialDescriptor descriptor, Runnable enable)
    {
        UITextbox control = new UITextbox(512, value ->
        {
            text.set(value);
            enable.run();
        });

        control.setText(text.get());

        /* A sprite names a sprite of an atlas, not a texture file, so it keeps the text box only */
        if ("sprite".equals(descriptor.materialType()))
        {
            this.field(fields, materialKey("texture"), control);

            return;
        }

        UIIcon pick = new UIIcon(Icons.SEARCH, button -> this.choose(materialKey("textures"), PhotonTextureCatalog.list(), text.get(), location ->
        {
            text.set(location);
            enable.run();
            control.setText(location);
        }));

        pick.tooltip(materialKey("pick_texture"));
        this.field(fields, materialKey("texture"), UI.row(control, pick));
    }

    private void unsupported(List<PhotonMaterialSnapshot.Unsupported> unsupported)
    {
        if (unsupported.isEmpty())
        {
            return;
        }

        UIElement fields = this.foldedGroup(materialKey("unsupported"), "unsupported");

        for (PhotonMaterialSnapshot.Unsupported item : unsupported)
        {
            String reason = switch (item.reason())
            {
                case "gradient", "curve", "graph_unavailable", "material_type", "no_public_accessor" -> item.reason();
                default -> "value_type";
            };
            String variable = item.variable().isEmpty() ? item.materialType() : item.variable();

            fields.add(help(materialKey("unsupported_row").format(item.objectName(), item.slot() + 1, variable,
                materialKey("reason." + reason).get())));
        }
    }

    /** Entries that no longer match a variable of the effect: kept (keys address entries by index). */
    private void orphans(List<PhotonMaterialEntry> orphans)
    {
        if (orphans.isEmpty())
        {
            return;
        }

        UIElement fields = this.group(materialKey("orphans"), "orphans");

        fields.add(help(materialKey("orphans_help")));

        for (PhotonMaterialEntry orphan : orphans)
        {
            fields.add(UI.row(
                UI.label(materialKey("orphan_row").format(orphan.objectName.get(), orphan.slot.get() + 1, orphan.variable.get()), 20, 0).labelAnchor(0F, 0.5F),
                this.removeIcon(() -> this.removeEntry(this.form.materials, orphan))
            ));
        }
    }
}
