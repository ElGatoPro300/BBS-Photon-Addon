package elgatopro300.bbsphoton.compat.cml;

import mchorse.bbs_mod.forms.forms.utils.IDynamicTrackContainer;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.base.BaseValueBasic;
import mchorse.bbs_mod.settings.values.base.BaseValueGroup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import elgatopro300.bbsphoton.forms.PhotonTrackEntry;
import elgatopro300.bbsphoton.forms.PhotonValueList;

/**
 * A Photon list whose entries are tracks of the form. The CML host only turns a list into tracks when it
 * is a dynamic track container; a plain list is one opaque property and yields none. Every visible Value of
 * every entry becomes the track {@code <entry>/<value id>}, so the stored paths stay the ones the film
 * and {@link CmlTrackGroups} already use.
 */
public class PhotonTrackList<T extends BaseValue> extends PhotonValueList<T> implements IDynamicTrackContainer
{
    public PhotonTrackList(String id, Function<String, T> factory)
    {
        super(id, factory);
    }

    private static boolean hasTrack(BaseValue entry, String id)
    {
        return !(entry instanceof PhotonTrackEntry track) || track.hasTrack(id);
    }

    @Override
    public List<String> getTrackPaths()
    {
        List<String> paths = new ArrayList<>();

        for (T entry : this.getAllTyped())
        {
            if (!(entry instanceof BaseValueGroup group))
            {
                continue;
            }

            for (BaseValue value : group.getAll())
            {
                if (value instanceof BaseValueBasic<?> && value.isVisible() && hasTrack(entry, value.getId()))
                {
                    paths.add(entry.getId() + "/" + value.getId());
                }
            }
        }

        return paths;
    }

    /** Leaves out the entries that are not listed on their own (a disabled material variable), unless one of their tracks has keys. */
    @Override
    public List<String> getTrackPaths(Predicate<String> hasKeys)
    {
        List<String> paths = this.getTrackPaths();
        Set<String> listed = new HashSet<>();

        for (T entry : this.getAllTyped())
        {
            if (!(entry instanceof PhotonTrackEntry track) || track.isListed())
            {
                listed.add(entry.getId());
            }
        }

        for (String path : paths)
        {
            if (hasKeys.test(path))
            {
                listed.add(path.substring(0, path.indexOf('/')));
            }
        }

        paths.removeIf((path) -> !listed.contains(path.substring(0, path.indexOf('/'))));

        return paths;
    }

    /** Entries are only added by the editor, so a path to a missing entry or Value has no track. */
    @Override
    public BaseValueBasic<?> findTrack(String entry, String channel)
    {
        BaseValue value = this.get(entry);

        if (value instanceof BaseValueGroup group && group.get(channel) instanceof BaseValueBasic<?> basic && basic.isVisible() && hasTrack(value, channel))
        {
            return basic;
        }

        return null;
    }
}
