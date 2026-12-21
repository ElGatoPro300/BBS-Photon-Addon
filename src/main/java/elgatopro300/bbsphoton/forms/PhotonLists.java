package elgatopro300.bbsphoton.forms;

import mchorse.bbs_mod.settings.values.base.BaseValue;

import java.lang.reflect.Constructor;
import java.util.function.Function;

/**
 * Creates the Photon lists of a form. On a CML host that exposes dynamic track containers the lists are
 * {@code PhotonTrackList}s, whose entries are tracks; on any other host, or an older CML, they are plain
 * lists. Reflection keeps this shared class free of host-only types, which the other hosts cannot load.
 */
public final class PhotonLists
{
    private static final String TRACK_LIST = "elgatopro300.bbsphoton.compat.cml.PhotonTrackList";

    private static Constructor<?> trackConstructor;
    private static boolean resolved;

    private PhotonLists()
    {}

    @SuppressWarnings("unchecked")
    public static <T extends BaseValue> PhotonValueList<T> create(String id, Function<String, T> factory)
    {
        Constructor<?> constructor = trackConstructor();

        if (constructor != null)
        {
            try
            {
                return (PhotonValueList<T>) constructor.newInstance(id, factory);
            }
            catch (ReflectiveOperationException | LinkageError e)
            {
                /* Falls back to the plain list below */
            }
        }

        return new PhotonValueList<>(id, factory);
    }

    private static synchronized Constructor<?> trackConstructor()
    {
        if (!resolved)
        {
            resolved = true;

            try
            {
                trackConstructor = Class.forName(TRACK_LIST).getConstructor(String.class, Function.class);
            }
            catch (ReflectiveOperationException | LinkageError e)
            {
                trackConstructor = null;
            }
        }

        return trackConstructor;
    }
}
