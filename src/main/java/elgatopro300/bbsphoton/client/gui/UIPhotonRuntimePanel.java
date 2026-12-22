package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.base.BaseValueNumber;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UIColor;
import mchorse.bbs_mod.ui.framework.elements.input.UIPropTransform;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.text.UITextbox;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIConfirmOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIListOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIMessageOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.ui.utils.UI;

import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.lowdragmc.photon.client.postfx.PhotonPostFX;
import com.lowdragmc.photon.client.postfx.runtime.CompiledEffect;
import com.lowdragmc.photon.client.postfx.runtime.PostEffectStack;
import elgatopro300.bbsphoton.client.render.PhotonFormRenderer;
import elgatopro300.bbsphoton.client.render.photon.PhotonBindingValues;
import elgatopro300.bbsphoton.client.render.photon.PhotonObjectCatalog;
import elgatopro300.bbsphoton.forms.PhotonAnchor;
import elgatopro300.bbsphoton.forms.PhotonBinding;
import elgatopro300.bbsphoton.forms.PhotonColors;
import elgatopro300.bbsphoton.forms.PhotonForm;
import elgatopro300.bbsphoton.forms.PhotonValueList;

/** Panels edit Values only. Runtime discovery exposes metadata, never playback ownership. */
public class UIPhotonRuntimePanel extends UIFormPanel<PhotonForm>
{
    /** A panel that was not drawn for this long was left (another tab, or another screen such as the Photon editor). */
    private static final long AWAY_NANOS = 1_000_000_000L;

    private final String section;
    private final PreviewClockSection previewClock = new PreviewClockSection();
    private boolean stale = true;
    private String shownEffect = "";
    private Object shownDefinition;
    private long lastRender;

    public UIPhotonRuntimePanel(UIForm editor, String section)
    {
        super(editor);
        this.section = section;
    }

    protected static IKey key(String key)
    {
        return L10n.lang("bbs_photon.runtime." + key);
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

    /** Fill {@code options} with this panel's section; subclasses build their own. */
    protected void build()
    {
        switch (this.section)
        {
            case "playback" -> this.playback();
            case "anchors" -> this.anchors();
            case "post" -> this.post();
            default -> this.bindings(this.form.parameters, false);
        }
    }

    protected UISection group(IKey title, String id)
    {
        UISection group = HostSections.create(title, "bbs_photon." + this.section + "." + id);
        this.options.add(group);
        return group;
    }

    private UIElement entryFields(String label, String id, int index)
    {
        IKey title = IKey.comp(List.of(key(label), IKey.constant(" " + index)));
        return this.group(title, id).fields;
    }

    protected void button(UIElement fields, String label, Runnable action)
    {
        fields.add(new UIButton(key(label), button -> action.run()));
    }

    protected void field(UIElement fields, String label, UIElement control)
    {
        fields.add(UI.label(key(label)), control);
    }

    private void toggle(UIElement fields, String label, ValueBoolean value)
    {
        UIToggle control = new UIToggle(key(label), value.get(), button -> value.set(button.getValue()));
        if ("film_sync".equals(label))
        {
            control.tooltip(key("film_sync_help"));
        }
        fields.add(control);
    }

    private void number(UIElement fields, String label, BaseValueNumber<?> value)
    {
        UITrackpad control = new UITrackpad(number -> HostEditorAccess.setNumber(value, number));
        control.setValue(value.get().doubleValue());
        control.limit(value.getMin().doubleValue(), value.getMax().doubleValue());
        this.field(fields, label, control);
    }

    private void text(UIElement fields, String label, ValueString value)
    {
        UITextbox control = new UITextbox(512, value::set);
        control.setText(value.get());
        this.field(fields, label, control);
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

    protected void choose(String title, List<String> choices, Consumer<String> callback)
    {
        this.choose(key(title), choices, callback);
    }

    protected void choose(IKey title, List<String> choices, Consumer<String> callback)
    {
        UIListOverlayPanel panel = new UIListOverlayPanel(title, callback);
        panel.addValues(choices);
        UIOverlay.addOverlay(this.getContext(), panel, 0.65F, 0.75F);
    }

    private void playback()
    {
        UIElement fields = this.group(key("playback"), "timing").fields;
        this.toggle(fields, "film_sync", this.form.filmSync);
        this.toggle(fields, "speed_override", this.form.speedOverride);
        this.number(fields, "speed", this.form.speed);
        this.number(fields, "offset", this.form.startOffset);
        fields = this.group(key("seed"), "seed").fields;
        this.toggle(fields, "fixed_seed", this.form.fixedSeed);
        UITextbox seed = new UITextbox(32, value ->
        {
            try { this.form.seed.set(Long.parseLong(value)); }
            catch (NumberFormatException e) { /* Keep the last valid seed while editing. */ }
        });
        seed.setText(this.form.seed.get().toString());
        this.field(fields, "seed", seed);
        fields = this.group(key("diagnostics"), "signals").fields;
        this.toggle(fields, "signals", this.form.signals);
        this.button(fields, "diagnostics", () ->
        {
            PhotonFormRenderer renderer = (PhotonFormRenderer) FormUtilsClient.getRenderer(this.form);
            List<String> rows = renderer.diagnostics();
            IKey message = rows.isEmpty() ? key("no_diagnostics") : IKey.constant(String.join("\n", rows));
            UIOverlay.addOverlay(this.getContext(), new UIMessageOverlayPanel(key("diagnostics"), message), 0.8F, 0.8F);
        });
    }

    private void pickObject(ValueString target, Runnable changed)
    {
        List<PhotonObjectCatalog.ObjectInfo> objects = PhotonObjectCatalog.inspect(this.form.photon_fx.get());
        List<String> labels = objects.stream().map(object -> object.name() + " | " + object.id()).toList();
        this.choose("object", labels, label ->
        {
            int index = labels.indexOf(label);
            if (index >= 0)
            {
                target.set(objects.get(index).id());
                changed.run();
                this.rebuild();
            }
        });
    }

    private void bindings(PhotonValueList<PhotonBinding> entries, boolean post)
    {
        this.button(this.options, "add", () -> { entries.append(); this.rebuild(); });
        int index = 0;
        for (PhotonBinding entry : entries.getList())
        {
            UIElement fields = this.entryFields("parameters", entries.getId() + "." + entry.getId(), ++index);
            this.toggle(fields, "enabled", entry.enabled);
            if (!post)
            {
                this.text(fields, "object", entry.target);
                this.button(fields, "pick_object", () -> this.pickObject(entry.target, () -> entry.property.set("")));
            }
            this.text(fields, "property", entry.property);
            this.button(fields, "pick_property", () -> this.pickProperty(entry, post));
            this.values(fields, entry);
            this.button(fields, "remove", () -> this.removeEntry(entries, entry));
        }
    }

    private void pickProperty(PhotonBinding entry, boolean post)
    {
        List<PhotonObjectCatalog.PropertyInfo> properties = new ArrayList<>();
        if (post)
        {
            CompiledEffect effect = PostEffectStack.resolveEffect(PhotonPostFX.parsePath(this.form.postEffect.get()));
            if (effect != null)
            {
                for (CompiledEffect.ParamSpec spec : effect.schema())
                {
                    Object value = spec.defaultValue();
                    String kind = value instanceof Vector4f ? "VECTOR4" : value instanceof Vector3f ? "VECTOR3"
                        : value instanceof Vector2f ? "VECTOR2" : value instanceof Boolean ? "BOOL"
                        : value instanceof Integer ? "INT" : value instanceof Number ? "FLOAT" : "";
                    if (!kind.isEmpty())
                    {
                        properties.add(new PhotonObjectCatalog.PropertyInfo(spec.name(), kind, value));
                    }
                }
            }
        }
        else
        {
            for (PhotonObjectCatalog.ObjectInfo object : PhotonObjectCatalog.inspect(this.form.photon_fx.get()))
            {
                if (object.id().equals(entry.target.get()))
                {
                    properties.addAll(object.properties());
                }
            }
        }
        this.choose("property", properties.stream().map(PhotonObjectCatalog.PropertyInfo::path).toList(), path ->
        {
            for (PhotonObjectCatalog.PropertyInfo property : properties)
            {
                if (property.path().equals(path) && !path.equals(entry.property.get()))
                {
                    entry.property.set(path);
                    entry.kind.set(property.kind());
                    /* It starts as the effect has it, so choosing a property changes nothing until its value is edited */
                    PhotonBindingValues.fill(entry, property.value());
                }
            }
            this.rebuild();
        });
    }

    private void values(UIElement fields, PhotonBinding entry)
    {
        switch (entry.kind.get())
        {
            case "BOOL" -> this.toggle(fields, "value", entry.flag);
            case "INT" -> this.number(fields, "value", entry.integer);
            case "COLOR" ->
            {
                UIColor color = new UIColor(value -> PhotonColors.set(entry.color, value)).withAlpha();
                color.setColor(PhotonColors.get(entry.color));
                this.field(fields, "value", color);
            }
            default ->
            {
                this.number(fields, "x", entry.x);
                if (List.of("NUMBER_FUNCTION3", "VECTOR2", "VECTOR3", "VECTOR4").contains(entry.kind.get()))
                {
                    this.number(fields, "y", entry.y);
                }
                if (List.of("NUMBER_FUNCTION3", "VECTOR3", "VECTOR4").contains(entry.kind.get()))
                {
                    this.number(fields, "z", entry.z);
                }
                if ("VECTOR4".equals(entry.kind.get()))
                {
                    this.number(fields, "w", entry.w);
                }
            }
        }
    }

    private void anchors()
    {
        this.button(this.options, "add", () -> { this.form.anchors.append(); this.rebuild(); });
        int index = 0;
        for (PhotonAnchor entry : this.form.anchors.getList())
        {
            UIElement fields = this.entryFields("anchors", "anchor." + entry.getId(), ++index);
            this.toggle(fields, "enabled", entry.enabled);
            this.text(fields, "object", entry.target);
            this.button(fields, "pick_object", () -> this.pickObject(entry.target, () -> {}));
            this.text(fields, "attachment", entry.attachment);
            this.button(fields, "pick_attachment", () ->
            {
                List<String> names = new ArrayList<>(FormUtilsClient.getRenderer(FormUtils.getRoot(this.form))
                    .collectMatrices(HostEditorAccess.entity(this.editor), 0F).keySet());
                names.sort(String::compareToIgnoreCase);
                this.choose("attachment", names, name -> { entry.attachment.set(name); this.rebuild(); });
            });
            UIPropTransform transform = new UIPropTransform().callbacks(() -> entry.offset);
            transform.setTransform(entry.offset.get());
            fields.add(transform);
            this.button(fields, "remove", () -> this.removeEntry(this.form.anchors, entry));
        }
    }

    private void post()
    {
        UIElement fields = this.group(key("effect"), "effect").fields;
        this.toggle(fields, "enabled", this.form.postEnabled);
        this.text(fields, "effect", this.form.postEffect);
        this.button(fields, "pick_effect", () -> this.choose("effect", PhotonPostFX.listEffectPaths().stream()
            .map(path -> path.replace(" (fullscreen)", "")).toList(), path ->
            { this.form.postEffect.set(path); this.rebuild(); }));
        this.number(fields, "weight", this.form.postWeight);
        this.bindings(this.form.postParameters, true);
    }
}
