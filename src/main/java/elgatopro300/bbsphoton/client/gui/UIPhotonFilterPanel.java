package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;

import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

import com.lowdragmc.photon.client.postfx.PhotonPostFX;
import com.lowdragmc.photon.client.postfx.runtime.CompiledEffect;
import com.lowdragmc.photon.client.postfx.runtime.PostEffectStack;
import elgatopro300.bbsphoton.client.render.photon.PhotonObjectCatalog;
import elgatopro300.bbsphoton.forms.PhotonBinding;

/** A post effect of Photon that the form adds over the whole screen, apart from the ones the timeline of the effect plays by itself. */
public class UIPhotonFilterPanel extends UIPhotonBindingsPanel
{
    private static String kind(Object value)
    {
        if (value instanceof Vector4f)
        {
            return "VECTOR4";
        }
        else if (value instanceof Vector3f)
        {
            return "VECTOR3";
        }
        else if (value instanceof Vector2f)
        {
            return "VECTOR2";
        }
        else if (value instanceof Boolean)
        {
            return "BOOL";
        }
        else if (value instanceof Integer)
        {
            return "INT";
        }

        return value instanceof Number ? "FLOAT" : "";
    }

    public UIPhotonFilterPanel(UIForm editor)
    {
        super(editor, "post");
    }

    @Override
    protected void build()
    {
        List<PhotonObjectCatalog.PropertyInfo> properties = this.properties();
        UIButton add = new UIButton(key("new_parameter"), button ->
        {
            this.form.postParameters.append();
            this.rebuild();
        });

        this.filter();

        add.setEnabled(!properties.isEmpty());
        this.options.add(add);

        for (PhotonBinding entry : this.form.postParameters.getList())
        {
            String name = entry.property.get();

            this.property(this.bindingGroup(this.form.postParameters, entry, name), entry, name, properties);
        }
    }

    private void filter()
    {
        UIElement fields = this.group(key("post"), "effect");
        String current = this.form.postEffect.get();

        fields.add(help(key("post_help")), this.toggle(key("enabled"), this.form.postEnabled, () -> {}));
        this.field(fields, key("effect"), this.picker(current, key("pick_effect"), () ->
        {
            List<String> paths = PhotonPostFX.listEffectPaths().stream().map(path -> path.replace(" (fullscreen)", "")).toList();

            this.choose(key("pick_effect"), paths, current, path ->
            {
                if (!path.equals(this.form.postEffect.get()))
                {
                    this.form.postEffect.set(path);
                    /* A filter is chosen to be seen */
                    this.form.postEnabled.set(true);
                }

                this.rebuild();
            });
        }));
        this.field(fields, key("weight"), this.trackpad(this.form.postWeight, () -> {}));
    }

    private List<PhotonObjectCatalog.PropertyInfo> properties()
    {
        List<PhotonObjectCatalog.PropertyInfo> properties = new ArrayList<>();
        String path = this.form.postEffect.get();
        CompiledEffect effect = path.isBlank() ? null : PostEffectStack.resolveEffect(PhotonPostFX.parsePath(path));

        if (effect == null)
        {
            return properties;
        }

        for (CompiledEffect.ParamSpec spec : effect.schema())
        {
            String kind = kind(spec.defaultValue());

            if (!kind.isEmpty())
            {
                properties.add(new PhotonObjectCatalog.PropertyInfo(spec.name(), kind, spec.defaultValue(), spec.name()));
            }
        }

        return properties;
    }
}
