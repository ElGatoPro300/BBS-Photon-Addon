package elgatopro300.bbsphoton.forms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Merges a catalog snapshot (the editable variables of an effect's materials) into a form's material
 * entries.
 *
 * <p>Entries are only ever <b>appended</b>: keyed film tracks address an entry by its index in the list,
 * so reordering or deleting entries would move keys onto other variables. A variable that left the
 * effect keeps its entry as an orphan (shown, never applied); a new variable gets a new, disabled entry
 * holding its authored value.</p>
 */
public final class PhotonMaterialSync
{
    private PhotonMaterialSync()
    {}

    public static Result sync(PhotonValueList<PhotonMaterialEntry> entries, List<PhotonMaterialDescriptor> descriptors)
    {
        Map<PhotonMaterialKey, PhotonMaterialEntry> existing = index(entries.getList());
        Set<PhotonMaterialKey> described = new HashSet<>();
        List<PhotonMaterialEntry> added = new ArrayList<>();

        for (PhotonMaterialDescriptor descriptor : descriptors)
        {
            PhotonMaterialKey key = descriptor.key();

            if (!described.add(key))
            {
                continue;
            }

            PhotonMaterialEntry entry = existing.get(key);

            if (entry != null)
            {
                entry.rename(descriptor);
            }
            else
            {
                entry = entries.append();
                entry.describe(descriptor);
                added.add(entry);
            }
        }

        return new Result(List.copyOf(added), orphans(entries.getList(), described));
    }

    /** The entries whose key is not among {@code described}, in list order. */
    public static List<PhotonMaterialEntry> orphans(List<PhotonMaterialEntry> entries, Set<PhotonMaterialKey> described)
    {
        List<PhotonMaterialEntry> orphans = new ArrayList<>();

        for (PhotonMaterialEntry entry : entries)
        {
            if (!described.contains(entry.key()))
            {
                orphans.add(entry);
            }
        }

        return List.copyOf(orphans);
    }

    /** The keys of a catalog snapshot. */
    public static Set<PhotonMaterialKey> keys(List<PhotonMaterialDescriptor> descriptors)
    {
        Set<PhotonMaterialKey> keys = new HashSet<>();

        for (PhotonMaterialDescriptor descriptor : descriptors)
        {
            keys.add(descriptor.key());
        }

        return keys;
    }

    /** Entries by key; when two entries share a key the first one (the oldest track path) wins. */
    public static Map<PhotonMaterialKey, PhotonMaterialEntry> index(List<PhotonMaterialEntry> entries)
    {
        Map<PhotonMaterialKey, PhotonMaterialEntry> map = new HashMap<>();

        for (PhotonMaterialEntry entry : entries)
        {
            map.putIfAbsent(entry.key(), entry);
        }

        return map;
    }

    /**
     * @param added   the entries created by this sync, disabled and holding their authored values
     * @param orphans the entries no longer described by the effect, kept in place
     */
    public record Result(List<PhotonMaterialEntry> added, List<PhotonMaterialEntry> orphans)
    {}
}
