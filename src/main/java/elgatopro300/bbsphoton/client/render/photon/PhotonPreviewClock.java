package elgatopro300.bbsphoton.client.render.photon;

/**
 * Session-only playback time of the form editor preview of a Photon form, for the hosts that have no preview clock of their
 * own (BBS 2.5 and FS). Pure state and arithmetic: it is never saved with a form or a film.
 */
public final class PhotonPreviewClock
{
    public static final float DEFAULT_WINDOW = 1200F;

    private static final double NANOS_PER_TICK = 50_000_000D;
    /* A longer gap means the preview was hidden or the game stalled: the clock goes on from where it was */
    private static final double MAX_FRAME_TICKS = 100D;

    private boolean playing;
    private float time;
    private float window = DEFAULT_WINDOW;
    private long lastNanos;

    public boolean isPlaying()
    {
        return this.playing;
    }

    public float getTime()
    {
        return this.time;
    }

    public float getWindow()
    {
        return this.window;
    }

    /** The time the scrub bar shows: it stops at the end of the window while the time goes on counting. */
    public float visibleTime()
    {
        return Math.min(this.time, this.window);
    }

    /** Advances the time by the real time since the last call, when playing; call it once or more per frame. */
    public void update(long nanos)
    {
        double ticks = this.lastNanos == 0L ? 0D : (nanos - this.lastNanos) / NANOS_PER_TICK;

        this.lastNanos = nanos;

        if (this.playing && ticks > 0D && ticks <= MAX_FRAME_TICKS)
        {
            this.time += (float) ticks;
        }
    }

    public void play()
    {
        this.playing = true;
    }

    public void pause()
    {
        this.playing = false;
    }

    public void toggle()
    {
        this.playing = !this.playing;
    }

    public void restart()
    {
        this.time = 0F;
    }

    public void setTime(float time)
    {
        this.time = Math.max(0F, time);
    }

    public void setWindow(float window)
    {
        this.window = Math.max(1F, window);
    }
}
