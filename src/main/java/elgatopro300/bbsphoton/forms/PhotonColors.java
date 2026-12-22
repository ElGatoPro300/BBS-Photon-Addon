package elgatopro300.bbsphoton.forms;

import mchorse.bbs_mod.settings.values.base.BaseKeyframeFactoryValue;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.core.ValueColor;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.utils.colors.Color;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import mchorse.bbs_mod.utils.keyframes.factories.IKeyframeFactory;

/**
 * The colours of a Photon form (a parameter, a material variable), as the same kind of Value as the colours of the other forms.
 *
 * <p>They used to be an ARGB integer, so their keys were integer keys; a host whose channels can turn those into colour keys
 * ({@code KeyframeChannel.convert}) gets a {@link ValueColor}, with the colour editor and the colour interpolation of any
 * colour track. The data is the same number either way. A host without that conversion keeps the integer, so the films that
 * already have keys on those tracks go on working there.</p>
 */
public final class PhotonColors
{
    private static final boolean COLOR_VALUES = canConvertChannels();

    private PhotonColors()
    {}

    public static BaseKeyframeFactoryValue<?> create(String id)
    {
        return COLOR_VALUES ? new ValueColor(id, Color.white()) : new ValueInt(id, -1).colorAlpha();
    }

    /** Whether the value is one of these colours. */
    public static boolean is(BaseValue value)
    {
        return value instanceof ValueColor || value instanceof ValueInt integer && integer.getSubtype() == ValueInt.Subtype.COLOR_ALPHA;
    }

    /** The colour as ARGB. */
    public static int get(BaseValue value)
    {
        if (value instanceof ValueColor color)
        {
            return color.get().getARGBColor();
        }

        return value instanceof ValueInt integer ? integer.get() : -1;
    }

    public static void set(BaseValue value, int argb)
    {
        if (value instanceof ValueColor color)
        {
            color.set(Color.rgba(argb));
        }
        else if (value instanceof ValueInt integer)
        {
            integer.set(argb);
        }
    }

    private static boolean canConvertChannels()
    {
        try
        {
            KeyframeChannel.class.getMethod("convert", IKeyframeFactory.class);

            return true;
        }
        catch (ReflectiveOperationException | LinkageError e)
        {
            return false;
        }
    }
}
