package elgatopro300.bbsphoton.forms;

import mchorse.bbs_mod.settings.values.base.BaseKeyframeFactoryValue;
import mchorse.bbs_mod.settings.values.core.ValueGroup;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;

import java.util.List;

/** Typed BBS tracks; property identities are interpreted only by the client adapter. */
public class PhotonBinding extends ValueGroup implements PhotonTrackEntry
{
    public final ValueBoolean enabled = new ValueBoolean("enabled", true);
    public final ValueString target = new ValueString("target", "");
    public final ValueString property = new ValueString("property", "");
    public final ValueString kind = new ValueString("kind", "FLOAT");
    public final ValueFloat x = new ValueFloat("x", 0F);
    public final ValueFloat y = new ValueFloat("y", 0F);
    public final ValueFloat z = new ValueFloat("z", 0F);
    public final ValueFloat w = new ValueFloat("w", 1F);
    public final ValueInt integer = new ValueInt("integer", 0);
    public final BaseKeyframeFactoryValue<?> color = PhotonColors.create("color");
    public final ValueBoolean flag = new ValueBoolean("flag", false);

    public PhotonBinding(String id)
    {
        super(id);
        this.add(this.enabled);
        this.add(this.target);
        this.add(this.property);
        this.add(this.kind);
        this.add(this.x);
        this.add(this.y);
        this.add(this.z);
        this.add(this.w);
        this.add(this.integer);
        this.add(this.color);
        this.add(this.flag);
    }

    /** Only the enable flag and the channels of the binding's kind are tracks; the identity strings are not. */
    @Override
    public boolean hasTrack(String id)
    {
        return switch (id)
        {
            case "enabled" -> true;
            case "x" -> !List.of("BOOL", "INT", "COLOR").contains(this.kind.get());
            case "y" -> List.of("NUMBER_FUNCTION3", "VECTOR2", "VECTOR3", "VECTOR4").contains(this.kind.get());
            case "z" -> List.of("NUMBER_FUNCTION3", "VECTOR3", "VECTOR4").contains(this.kind.get());
            case "w" -> "VECTOR4".equals(this.kind.get());
            case "integer" -> "INT".equals(this.kind.get());
            case "color" -> "COLOR".equals(this.kind.get());
            case "flag" -> "BOOL".equals(this.kind.get());
            default -> false;
        };
    }
}
