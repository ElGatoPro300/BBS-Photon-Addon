package elgatopro300.bbsphoton.client.render.photon;

import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import com.lowdragmc.photon.client.gameobject.emitter.data.number.NumberFunction;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.NumberFunction3;
import elgatopro300.bbsphoton.forms.PhotonBinding;
import elgatopro300.bbsphoton.forms.PhotonColors;

/** Writes a value as Photon holds it into the typed Values of a binding. */
public final class PhotonBindingValues
{
    /** Where a curve or a random range is read: its middle, since a binding holds one constant and the ends are often zero. */
    private static final float MIDDLE = 0.5F;

    private PhotonBindingValues()
    {}

    /** Leaves the binding as it is when the value is missing or of an unknown type. */
    public static void fill(PhotonBinding entry, Object value)
    {
        if (value instanceof Boolean flag)
        {
            entry.flag.set(flag);
        }
        else if (value instanceof NumberFunction3 function)
        {
            vector(entry, sample(function.x).floatValue(), sample(function.y).floatValue(), sample(function.z).floatValue(), entry.w.get());
        }
        else if (value instanceof NumberFunction function)
        {
            number(entry, sample(function));
        }
        else if (value instanceof Vector2f vector)
        {
            vector(entry, vector.x, vector.y, entry.z.get(), entry.w.get());
        }
        else if (value instanceof Vector3f vector)
        {
            vector(entry, vector.x, vector.y, vector.z, entry.w.get());
        }
        else if (value instanceof Vector4f vector)
        {
            vector(entry, vector.x, vector.y, vector.z, vector.w);
        }
        else if (value instanceof Number number)
        {
            number(entry, number);
        }
    }

    private static Number sample(NumberFunction function)
    {
        return function.get(MIDDLE, () -> MIDDLE);
    }

    private static void number(PhotonBinding entry, Number number)
    {
        switch (entry.kind.get())
        {
            case "INT" -> entry.integer.set(number.intValue());
            case "COLOR" -> PhotonColors.set(entry.color, number.intValue());
            default -> entry.x.set(PhotonRuntimeParameters.finite(number.floatValue()));
        }
    }

    private static void vector(PhotonBinding entry, float x, float y, float z, float w)
    {
        entry.x.set(PhotonRuntimeParameters.finite(x));
        entry.y.set(PhotonRuntimeParameters.finite(y));
        entry.z.set(PhotonRuntimeParameters.finite(z));
        entry.w.set(PhotonRuntimeParameters.finite(w));
    }
}
