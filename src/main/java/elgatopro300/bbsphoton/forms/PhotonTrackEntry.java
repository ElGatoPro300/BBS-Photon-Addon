package elgatopro300.bbsphoton.forms;

/** An entry of a Photon list that decides which of its Values are tracks of the timeline. */
public interface PhotonTrackEntry
{
    /** Whether the Value with this id is a track of the entry in its current state (for example, its kind). */
    boolean hasTrack(String id);

    /** Whether the timeline lists the tracks of the entry while none of them has keys. */
    default boolean isListed()
    {
        return true;
    }
}
