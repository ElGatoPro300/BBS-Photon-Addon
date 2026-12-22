package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.forms.renderers.FormRenderingContext;

import java.util.Map;
import java.util.WeakHashMap;

import elgatopro300.bbsphoton.forms.PhotonForm;

/**
 * The preview clocks of the Photon forms that are open in a form editor of a host without a preview clock of its own. A clock
 * belongs to the form being edited (the editor works on a copy, so every session has a new one) and goes away with it.
 */
public final class PhotonPreviewClocks
{
    private static final Map<PhotonForm, PhotonPreviewClock> CLOCKS = new WeakHashMap<>();

    private PhotonPreviewClocks()
    {}

    /** The clock of the form, made (and playing, so that the effect plays at once) the first time it is asked for. */
    public static synchronized PhotonPreviewClock ensure(PhotonForm form)
    {
        return CLOCKS.computeIfAbsent(form, key ->
        {
            PhotonPreviewClock clock = new PhotonPreviewClock();

            clock.play();

            return clock;
        });
    }

    public static synchronized PhotonPreviewClock find(PhotonForm form)
    {
        return CLOCKS.get(form);
    }

    /** Whether the preview of this draw is timed by the own clock of the addon: only on hosts that need it, in the form editor. */
    public static boolean drives(PhotonForm form, FormRenderingContext context)
    {
        return HostRenderAccess.addonPreviewClock() && context.modelRenderer && find(form) != null;
    }

    /** Moves the clock of the form to now; once per draw, before anything reads the time. */
    public static void update(PhotonForm form, FormRenderingContext context)
    {
        if (drives(form, context))
        {
            find(form).update(System.nanoTime());
        }
    }

    /** The tick the preview is at: the time of the clock where it drives the draw, else what the host says. */
    public static float previewTick(PhotonForm form, FormRenderingContext context)
    {
        return drives(form, context) ? find(form).getTime() : HostRenderAccess.preview(context);
    }
}
