package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.base.BaseValueNumber;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIConfirmOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIListOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.colors.Colors;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import elgatopro300.bbsphoton.client.render.photon.PhotonObjectCatalog;
import elgatopro300.bbsphoton.forms.PhotonForm;
import elgatopro300.bbsphoton.forms.PhotonValueList;

/**
 * A Photon tab whose options depend on the effect: it builds them when they are outdated and has the widgets the tabs share. The tabs edit
 * Values only; the discovery of the runtime gives them metadata, never the playback.
 */
public abstract class UIPhotonOptionsPanel extends UIFormPanel<PhotonForm>
{
    /** A panel that was not drawn for this long was left (another tab, or another screen such as the Photon editor). */
    private static final long AWAY_NANOS = 1_000_000_000L;
    private static final List<String> AXES = List.of("x", "y", "z", "w");
    private static final int[] AXIS_COLORS = {Colors.RED, Colors.GREEN, Colors.BLUE, Colors.WHITE};

    private final String section;
    private final PreviewClockSection previewClock = new PreviewClockSection();
    private boolean stale = true;
    private String shownEffect = "";
    private Object shownDefinition;
    private long lastRender;

    protected static IKey key(String key)
    {
        return L10n.lang("bbs_photon.runtime." + key);
    }

    /** A text that takes the lines it needs, unlike a label, which is cut at the width of the panel. */
    protected static UIText help(IKey text)
    {
        return new UIText(text).color(Colors.setA(Colors.WHITE, 0.6F), true);
    }

    /** @param section the name of the tab in the ids of its sections, which remember whether they are folded */
    public UIPhotonOptionsPanel(UIForm editor, String section)
    {
        super(editor);

        this.section = section;
    }

    @Override
    public void startEdit(PhotonForm form)
    {
        super.startEdit(form);
        this.previewClock.bind(this.editor, form);
        /* Built when it is first drawn: the Materials panel adds entries to the form, which must not happen in a tab nobody opened */
        this.stale = true;
    }

    @Override
    public void render(UIContext context)
    {
        if (this.form != null && this.isOutdated())
        {
            this.rebuild();
        }

        this.lastRender = System.nanoTime();

        super.render(context);
    }

    /**
     * Whether what the panel shows may no longer be what the effect has: another effect was picked, Photon dropped the loaded one (it does
     * when an effect is exported or the resources are reloaded), or the panel comes back after a while, which covers the library materials
     * and shader graphs that Photon saves without dropping the effect. An effect that failed to load is not asked for again on every frame.
     */
    private boolean isOutdated()
    {
        String effect = this.form.photon_fx.get();

        return this.stale
            || System.nanoTime() - this.lastRender > AWAY_NANOS
            || !effect.equals(this.shownEffect)
            || this.shownDefinition != null && PhotonObjectCatalog.definition(effect) != this.shownDefinition;
    }

    protected void rebuild()
    {
        this.stale = false;
        this.shownEffect = this.form.photon_fx.get();
        this.shownDefinition = PhotonObjectCatalog.definition(this.shownEffect);
        this.options.removeAll();
        this.previewClock.addTo(this.options);
        this.build();
        this.resize();
    }

    /** Fills {@code options} with what this tab edits. */
    protected abstract void build();

    private String sectionId(String id)
    {
        return "bbs_photon." + this.section + "." + id;
    }

    protected UIElement group(IKey title, String id)
    {
        UISection group = HostSections.create(title, this.sectionId(id));

        this.options.add(group);

        return group.fields;
    }

    /** A section that starts folded: what few users need. */
    protected UIElement foldedGroup(IKey title, String id)
    {
        UISection group = HostSections.createFolded(title, this.sectionId(id));

        this.options.add(group);

        return group.fields;
    }

    protected void field(UIElement fields, IKey label, UIElement control)
    {
        fields.add(UI.label(label), control);
    }

    protected UIToggle toggle(IKey label, ValueBoolean value, Runnable changed)
    {
        return new UIToggle(label, value.get(), button ->
        {
            value.set(button.getValue());
            changed.run();
        });
    }

    protected UITrackpad trackpad(BaseValueNumber<?> number, Runnable changed)
    {
        UITrackpad control = new UITrackpad(value ->
        {
            HostEditorAccess.setNumber(number, value);
            changed.run();
        });

        if (number instanceof ValueInt)
        {
            control.integer();
        }

        control.limit(number.getMin().doubleValue(), number.getMax().doubleValue());
        control.setValue(number.get().doubleValue());

        return control;
    }

    /** One number under "Value", or the axes of a vector in one row, told apart by their colour and tooltip. */
    protected void numbers(UIElement fields, List<BaseValueNumber<?>> numbers, Runnable changed)
    {
        if (numbers.size() == 1)
        {
            this.field(fields, key("value"), this.trackpad(numbers.get(0), changed));

            return;
        }

        UIElement row = UI.row();

        for (int i = 0; i < numbers.size(); i++)
        {
            UITrackpad control = this.trackpad(numbers.get(i), changed);

            control.textbox.setColor(AXIS_COLORS[i]);
            control.tooltip(key(AXES.get(i)));
            row.add(control);
        }

        this.field(fields, key("value"), row);
    }

    protected UIIcon removeIcon(Runnable remove)
    {
        UIIcon icon = new UIIcon(Icons.TRASH, button -> remove.run());

        icon.tooltip(key("remove"));

        return icon;
    }

    /** A button that shows what is chosen, or asks to choose when nothing is. The full text is in the tooltip, as a long one is cut. */
    protected UIButton picker(String chosen, IKey prompt, Runnable open)
    {
        UIButton button = new UIButton(chosen.isEmpty() ? prompt : IKey.constant(chosen), b -> open.run());

        button.tooltip(chosen.isEmpty() ? prompt : IKey.constant(chosen));

        return button;
    }

    protected void choose(IKey title, Collection<String> choices, String current, Consumer<String> callback)
    {
        UIListOverlayPanel panel = new UIListOverlayPanel(title, callback);

        panel.addValues(choices);
        panel.setValue(current);
        UIOverlay.addOverlay(this.getContext(), panel, 0.65F, 0.75F);
    }

    /** Chooses an object of the effect by its name and keeps its UUID. */
    protected UIButton objectPicker(PhotonObjectNames names, ValueString target, Runnable changed)
    {
        String current = names.object(target.get());

        return this.picker(current, key("pick_object"), () ->
        {
            Map<String, String> objects = names.objects();

            this.choose(key("pick_object"), new ArrayList<>(objects.keySet()), current, name ->
            {
                String id = objects.get(name);

                if (id != null && !id.equals(target.get()))
                {
                    target.set(id);
                    changed.run();
                    this.rebuild();
                }
            });
        });
    }

    /** The first row of an entry of a list: whether it is on, and the icon that removes it. */
    protected <T extends BaseValue> UIElement entryHeader(PhotonValueList<T> entries, T entry, ValueBoolean enabled)
    {
        return UI.row(this.toggle(key("enabled"), enabled, () -> {}), this.removeIcon(() -> this.removeEntry(entries, entry)));
    }

    /** The button that adds an entry, or a notice when there is no effect whose objects could be chosen. */
    protected void addButton(IKey label, Runnable append)
    {
        UIButton add = new UIButton(label, button ->
        {
            append.run();
            this.rebuild();
        });

        if (this.form.photon_fx.get().isBlank())
        {
            add.setEnabled(false);
            this.options.add(help(L10n.lang("bbs_photon.materials.no_effect")));
        }

        this.options.add(add);
    }

    /**
     * Removes an entry of a list. The tracks of a film address the entries by their place in the list, so the user is asked first when
     * there are entries after it, whose keyframes would end up on another entry.
     */
    protected <T extends BaseValue> void removeEntry(PhotonValueList<T> entries, T entry)
    {
        List<T> list = entries.getList();
        Runnable delete = () ->
        {
            entries.delete(entry);
            this.rebuild();
        };

        if (list.indexOf(entry) == list.size() - 1)
        {
            delete.run();

            return;
        }

        UIOverlay.addOverlay(this.getContext(), new UIConfirmOverlayPanel(key("remove"), key("remove_help"), confirmed ->
        {
            if (confirmed)
            {
                delete.run();
            }
        }));
    }
}
