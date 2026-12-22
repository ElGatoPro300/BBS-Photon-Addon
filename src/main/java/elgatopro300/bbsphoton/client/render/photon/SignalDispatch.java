package elgatopro300.bbsphoton.client.render.photon;

import java.lang.reflect.Field;

import com.lowdragmc.photon.client.fx.timeline.TimelinePlayer;

/**
 * Whether the timeline of an effect gives its signals. Photon gives, at each tick, the signals since the last tick it gave any, and it does
 * not move that mark while the dispatch is off: turned on again after a jump of the clock, it gave at once all the signals jumped over. So
 * the mark is moved to the present when the dispatch is turned on. Photon has no public way to do it; without the fields it works as before.
 */
final class SignalDispatch
{
    private static final Field LAST_SIGNAL = field("lastSignalTick");
    private static final Field LAST_EVALUATION = field("lastEvalTime");

    private boolean open;

    private static Field field(String name)
    {
        try
        {
            Field field = TimelinePlayer.class.getDeclaredField(name);

            field.setAccessible(true);

            return field;
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            return null;
        }
    }

    private static void skipToPresent(TimelinePlayer player)
    {
        if (LAST_SIGNAL == null || LAST_EVALUATION == null)
        {
            return;
        }

        try
        {
            LAST_SIGNAL.setDouble(player, LAST_EVALUATION.getDouble(player));
        }
        catch (IllegalAccessException e)
        {
            /* The fields were made accessible above */
        }
    }

    void set(TimelinePlayer player, boolean open)
    {
        if (open && !this.open)
        {
            skipToPresent(player);
        }

        this.open = open;
        player.setSignalDispatch(open);
    }

    /** The timeline is a new one, which starts from its beginning. */
    void renew()
    {
        this.open = false;
    }
}
