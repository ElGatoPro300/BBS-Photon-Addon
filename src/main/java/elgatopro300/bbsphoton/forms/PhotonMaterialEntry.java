package elgatopro300.bbsphoton.forms;

import mchorse.bbs_mod.data.types.BaseType;
import mchorse.bbs_mod.data.types.MapType;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.base.BaseValueGroup;
import mchorse.bbs_mod.settings.values.core.ValueGroup;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;

import java.util.ArrayList;
import java.util.List;

/**
 * One editable variable of one material of a Photon effect, as a keyed form value. The identity fields are
 * persisted but hidden from the timeline; only {@code enabled} and the Values of the entry's
 * {@link PhotonMaterialKind} become tracks (a float variable has one track, a vec3 three...).
 *
 * <p>The host list creates an entry before it reads the entry's data, so the kind is only known at
 * {@link #fromData} or {@link #copy}: both configure the typed Values first, then fill them.</p>
 */
public class PhotonMaterialEntry extends ValueGroup implements PhotonTrackEntry
{
    public final ValueBoolean enabled = new ValueBoolean("enabled", false);
    public final ValueString target = new ValueString("target", "");
    public final ValueInt slot = new ValueInt("slot", 0);
    public final ValueString materialType = new ValueString("material_type", "");
    public final ValueString variable = new ValueString("variable", "");
    public final ValueString kind = new ValueString("kind", "");
    public final ValueString objectName = new ValueString("object_name", "");
    public final ValueString materialLabel = new ValueString("material_label", "");

    private final List<BaseValue> components = new ArrayList<>();

    private static BaseValue createComponent(PhotonMaterialKind kind, String id)
    {
        return switch (id)
        {
            case "integer" -> new ValueInt(id, 0);
            case "flag" -> new ValueBoolean(id, false);
            case "color" -> PhotonColors.create(id);
            case "intensity" -> new ValueFloat(id, 1F, 0F, Float.MAX_VALUE);
            case "texture" -> new ValueString(id, "");
            default -> new ValueFloat(id, kind == PhotonMaterialKind.VEC4 && id.equals("w") ? 1F : 0F);
        };
    }

    private static double number(BaseValue component)
    {
        if (PhotonColors.is(component))
        {
            return PhotonColors.get(component);
        }
        else if (component instanceof ValueFloat value)
        {
            return value.get();
        }
        else if (component instanceof ValueInt value)
        {
            return value.get();
        }
        else if (component instanceof ValueBoolean value)
        {
            return value.get() ? 1D : 0D;
        }

        return 0D;
    }

    private static void setNumber(BaseValue component, double number)
    {
        if (PhotonColors.is(component))
        {
            /* An ARGB colour is exact in a double, so the cast loses nothing */
            PhotonColors.set(component, (int) Math.round(number));
        }
        else if (component instanceof ValueFloat value)
        {
            value.set((float) number);
        }
        else if (component instanceof ValueInt value)
        {
            /* Ints and ARGB colours are exact in a double, so the cast loses nothing */
            value.set((int) Math.round(number));
        }
        else if (component instanceof ValueBoolean value)
        {
            value.set(number != 0D);
        }
    }

    public PhotonMaterialEntry(String id)
    {
        super(id);

        this.add(this.enabled);
        this.add(this.target.invisible());
        this.add(this.slot.invisible());
        this.add(this.materialType.invisible());
        this.add(this.variable.invisible());
        this.add(this.kind.invisible());
        this.add(this.objectName.invisible());
        this.add(this.materialLabel.invisible());
    }

    /** The identity fields are invisible and the others are the ones of the kind, so every visible Value is a track. */
    @Override
    public boolean hasTrack(String id)
    {
        return true;
    }

    /** An effect has many variables and most stay as authored: only the ones in use are listed. */
    @Override
    public boolean isListed()
    {
        return this.enabled.get();
    }

    /** The kind of this entry, or {@code null} while it is unconfigured or holds an unknown kind. */
    public PhotonMaterialKind getKind()
    {
        return PhotonMaterialKind.parse(this.kind.get());
    }

    public PhotonMaterialKey key()
    {
        return new PhotonMaterialKey(this.target.get(), this.slot.get(), this.materialType.get(),
            this.variable.get(), this.getKind());
    }

    /** The Values of the entry's kind, in track order. */
    public List<BaseValue> getComponents()
    {
        return List.copyOf(this.components);
    }

    /**
     * Replace the typed Values with the ones of {@code kind}. Does nothing when the entry already has that
     * kind, so a configured entry keeps its Values (and their listeners).
     */
    public void configure(PhotonMaterialKind kind)
    {
        if (kind == null || (kind == this.getKind() && !this.components.isEmpty()))
        {
            return;
        }

        for (BaseValue component : this.components)
        {
            this.remove(component);
        }

        this.components.clear();
        this.kind.set(kind.name());

        for (String id : kind.components)
        {
            BaseValue component = createComponent(kind, id);

            this.components.add(component);
            this.add(component);
        }
    }

    /** Take the identity, display names and authored value of a catalog descriptor. */
    public void describe(PhotonMaterialDescriptor descriptor)
    {
        this.configure(descriptor.kind());
        this.target.set(descriptor.target());
        this.slot.set(descriptor.slot());
        this.materialType.set(descriptor.materialType());
        this.variable.set(descriptor.variable());
        this.objectName.set(descriptor.objectName());
        this.materialLabel.set(descriptor.materialLabel());
        this.setValue(descriptor.authored());
    }

    /** Refresh only the display names, which may change in Photon without changing the identity. */
    public void rename(PhotonMaterialDescriptor descriptor)
    {
        if (!this.objectName.get().equals(descriptor.objectName()))
        {
            this.objectName.set(descriptor.objectName());
        }

        if (!this.materialLabel.get().equals(descriptor.materialLabel()))
        {
            this.materialLabel.set(descriptor.materialLabel());
        }
    }

    /** The current value of the entry, or {@code null} while it has no known kind. */
    public PhotonMaterialValue getValue()
    {
        PhotonMaterialKind kind = this.getKind();

        if (kind == null || this.components.size() != kind.components.size())
        {
            return null;
        }

        if (kind.text)
        {
            return PhotonMaterialValue.text(kind, ((ValueString) this.components.get(0)).get());
        }

        double[] numbers = new double[this.components.size()];

        for (int i = 0; i < numbers.length; i++)
        {
            numbers[i] = number(this.components.get(i));
        }

        return PhotonMaterialValue.numbers(kind, numbers);
    }

    /** Write {@code value} into the typed Values; ignored when its kind is not this entry's kind. */
    public void setValue(PhotonMaterialValue value)
    {
        if (value == null || value.kind() != this.getKind())
        {
            return;
        }

        if (value.kind().text)
        {
            ((ValueString) this.components.get(0)).set(value.text());

            return;
        }

        for (int i = 0; i < this.components.size(); i++)
        {
            setNumber(this.components.get(i), value.number(i));
        }
    }

    @Override
    public void fromData(BaseType data)
    {
        if (data.isMap())
        {
            MapType map = data.asMap();

            if (map.has(this.kind.getId()))
            {
                this.configure(PhotonMaterialKind.parse(map.getString(this.kind.getId())));
            }
        }

        super.fromData(data);
    }

    @Override
    public void copy(BaseValueGroup group)
    {
        if (group instanceof PhotonMaterialEntry other)
        {
            this.configure(other.getKind());
        }

        super.copy(group);
    }
}
