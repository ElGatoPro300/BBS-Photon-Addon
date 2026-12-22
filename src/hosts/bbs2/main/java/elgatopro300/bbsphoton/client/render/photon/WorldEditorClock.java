package elgatopro300.bbsphoton.client.render.photon;

import mchorse.bbs_mod.forms.renderers.FormRenderingContext;

import elgatopro300.bbsphoton.forms.PhotonForm;

/** The time of the form editor for the draw of a form in the world while it is edited there (F7): the clock of the addon, as in the viewport. */
public final class WorldEditorClock
{
    /** The tick the editor is at, or NaN when this draw is not the one of a form that is open in it. */
    public float tick(PhotonForm form, FormRenderingContext context)
    {
        PhotonPreviewClock clock = WorldFormEditor.find(form, context) == null ? null : PhotonPreviewClocks.find(form);

        if (clock == null)
        {
            return Float.NaN;
        }

        clock.update(System.nanoTime());

        return clock.getTime();
    }
}
