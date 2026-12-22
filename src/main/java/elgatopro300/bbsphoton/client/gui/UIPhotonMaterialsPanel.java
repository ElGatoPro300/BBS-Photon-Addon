package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.base.BaseValueNumber;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UIColor;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.text.UITextbox;
import mchorse.bbs_mod.ui.utils.UI;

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
 * material slot. Opening the panel (or the sync button) merges the effect's catalog into the form's
 * entries; nothing is removed. Editing a value enables its entry, so the instance draws it at once.
 */
public class UIPhotonMaterialsPanel extends UIPhotonRuntimePanel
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
            this.options.add(UI.label(materialKey("no_effect")));

            return;
        }

        PhotonMaterialSnapshot snapshot = PhotonMaterialCatalog.inspect(effect);
        UIButton sync = new UIButton(materialKey("sync"), button -> this.rebuild());

        sync.tooltip(materialKey("sync_help"));
        this.options.add(sync);

        if (snapshot.descriptors().isEmpty() && snapshot.unsupported().isEmpty())
        {
            /* An effect that failed to load (or a target without a catalog) lists nothing: syncing then would
             * turn every saved entry into an orphan the user could delete, so the entries are left alone */
            this.options.add(UI.label(materialKey("empty")));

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
                .format(descriptor.objectName(), descriptor.slot() + 1, descriptor.materialLabel()), key).fields);

            this.row(fields, entry, descriptor);
        }
    }

    private void row(UIElement fields, PhotonMaterialEntry entry, PhotonMaterialDescriptor descriptor)
    {
        UIToggle enabled = new UIToggle(IKey.constant(descriptor.variable()), entry.enabled.get(), toggle -> entry.enabled.set(toggle.getValue()));
        Runnable enable = () ->
        {
            if (!entry.enabled.get())
            {
                entry.enabled.set(true);
                enabled.setValue(true);
            }
        };

        enabled.tooltip(key("enabled"));
        fields.add(enabled);
        this.editors(fields, entry, descriptor, enable);
        fields.add(new UIButton(materialKey("reset"), button ->
        {
            entry.setValue(descriptor.authored());
            entry.enabled.set(false);
            this.rebuild();
        }));
    }

    /** The editors of an entry's typed Values; any edit enables the entry. */
    private void editors(UIElement fields, PhotonMaterialEntry entry, PhotonMaterialDescriptor descriptor, Runnable enable)
    {
        List<BaseValue> components = entry.getComponents();

        for (BaseValue component : components)
        {
            String id = component.getId();

            if (component instanceof ValueBoolean flag)
            {
                fields.add(new UIToggle(key("value"), flag.get(), toggle ->
                {
                    flag.set(toggle.getValue());
                    enable.run();
                }));
            }
            else if ("color".equals(id) && PhotonColors.is(component))
            {
                UIColor control = new UIColor(value ->
                {
                    PhotonColors.set(component, value);
                    enable.run();
                }).withAlpha();

                control.setColor(PhotonColors.get(component));
                this.field(fields, "value", control);
            }
            else if (component instanceof ValueString text)
            {
                UITextbox control = new UITextbox(512, value ->
                {
                    text.set(value);
                    enable.run();
                });

                control.setText(text.get());
                fields.add(UI.label(materialKey("texture")), control);

                /* A sprite names a sprite of an atlas, not a texture file, so it keeps the text box only */
                if (!"sprite".equals(descriptor.materialType()))
                {
                    fields.add(new UIButton(materialKey("pick_texture"), button -> this.choose(materialKey("textures"),
                        PhotonTextureCatalog.list(), location ->
                        {
                            text.set(location);
                            enable.run();
                            control.setText(location);
                        })));
                }
            }
            else if (component instanceof BaseValueNumber<?> number)
            {
                fields.add(UI.label(this.componentLabel(id, components.size())), this.trackpad(number, enable));
            }
        }
    }

    private UITrackpad trackpad(BaseValueNumber<?> number, Runnable enable)
    {
        UITrackpad control = new UITrackpad(value ->
        {
            HostEditorAccess.setNumber(number, value);
            enable.run();
        });

        if (number instanceof ValueInt)
        {
            control.integer();
        }

        control.limit(number.getMin().doubleValue(), number.getMax().doubleValue());
        control.setValue(number.get().doubleValue());

        return control;
    }

    /** "Value" for a single number, the axis for vectors, "Intensity" for the HDR colour's second track. */
    private IKey componentLabel(String id, int count)
    {
        if ("intensity".equals(id))
        {
            return materialKey("intensity");
        }

        return count == 1 ? key("value") : key(id);
    }

    private void unsupported(List<PhotonMaterialSnapshot.Unsupported> unsupported)
    {
        if (unsupported.isEmpty())
        {
            return;
        }

        UIElement fields = this.group(materialKey("unsupported"), "unsupported").fields;

        for (PhotonMaterialSnapshot.Unsupported item : unsupported)
        {
            String reason = switch (item.reason())
            {
                case "gradient", "curve", "graph_unavailable", "material_type", "no_public_accessor" -> item.reason();
                default -> "value_type";
            };
            String variable = item.variable().isEmpty() ? item.materialType() : item.variable();

            fields.add(UI.label(materialKey("unsupported_row").format(item.objectName(), item.slot() + 1, variable,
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

        UIElement fields = this.group(materialKey("orphans"), "orphans").fields;

        fields.add(UI.label(materialKey("orphans_help")));

        for (PhotonMaterialEntry orphan : orphans)
        {
            fields.add(UI.label(materialKey("orphan_row").format(orphan.objectName.get(), orphan.slot.get() + 1, orphan.variable.get())));
            fields.add(new UIButton(key("remove"), button ->
            {
                this.form.materials.delete(orphan);
                this.rebuild();
            }));
        }
    }
}
