package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.modifiers.runtime.ModifierPreviewClock;
import mchorse.bbs_mod.ui.forms.editors.UIFormEditor;

import elgatopro300.bbsphoton.forms.PhotonForm;

/**
 * The time of the form editor for the draw of a form in the world while it is edited there (F7). The editor moves its clock when it draws
 * its viewport, which it does not do in the world when the gizmos are hidden there, so then the clock is moved from here.
 */
public final class WorldEditorClock
{
    private static final double NANOS_PER_TICK = 50_000_000D;
    /** The clock is seen still in several draws of one frame too (the shadows), so it has to be for a while to be taken as not moved. */
    private static final long STALLED_NANOS = 100_000_000L;
    /** A longer gap means the game stalled: the clock goes on from where it was. */
    private static final double MAX_FRAME_TICKS = 20D;

    private float seenTime = Float.NaN;
    private long seenChange;
    private long lastDraw;

    /** The tick the editor is at, or NaN when this draw is not the one of a form that is open in it. */
    public float tick(PhotonForm form, FormRenderingContext context)
    {
        UIFormEditor editor = WorldFormEditor.find(form, context);

        if (editor == null)
        {
            this.seenTime = Float.NaN;

            return Float.NaN;
        }

        this.follow(editor.getPreviewClock(), System.nanoTime());

        return editor.getPreviewTick(editor.getContext());
    }

    private void follow(ModifierPreviewClock clock, long now)
    {
        if (!clock.isPlaying() || clock.getTime() != this.seenTime)
        {
            this.seenChange = now;
        }
        else if (now - this.seenChange >= STALLED_NANOS)
        {
            double ticks = (now - this.lastDraw) / NANOS_PER_TICK;

            clock.advance(ticks > MAX_FRAME_TICKS ? 0F : (float) ticks);
        }

        this.seenTime = clock.getTime();
        this.lastDraw = now;
    }
}
