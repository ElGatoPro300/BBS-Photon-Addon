package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.BBSSettings;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.utils.UILabel;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.MathUtils;
import mchorse.bbs_mod.utils.colors.Colors;

import elgatopro300.bbsphoton.client.render.photon.PhotonPreviewClock;

/**
 * Play/pause, restart, scrub bar and window length on the first row, the tick on the second: the controls of the preview clock
 * of the addon, for the hosts that have none in their form editor. Built from the basic elements every host has.
 */
public class PhotonClockControls extends UIElement
{
    private static final int BUTTON_SIZE = 20;
    private static final int GAP = 2;
    private static final int TIMELINE_X = (BUTTON_SIZE + GAP) * 2;
    private static final int WINDOW_WIDTH = 56;
    private static final int TICK_LABEL_WIDTH = 40;
    private static final int SECOND_ROW_Y = BUTTON_SIZE + GAP;

    private final UIIcon playPause;
    private final UIIcon restart;
    private final Timeline timeline;
    private final UITrackpad windowTrackpad;
    private final UILabel tickLabel;
    private final UITrackpad tickTrackpad;

    private PhotonPreviewClock clock;

    public PhotonClockControls()
    {
        this.playPause = new UIIcon(() -> this.clock != null && this.clock.isPlaying() ? Icons.PAUSE : Icons.PLAY, (b) ->
        {
            if (this.clock != null)
            {
                this.clock.toggle();
            }
        });
        this.playPause.tooltip(L10n.lang("bbs_photon.ui.preview_play"));

        this.restart = new UIIcon(Icons.REFRESH, (b) ->
        {
            if (this.clock != null)
            {
                this.clock.restart();
            }
        });
        this.restart.tooltip(L10n.lang("bbs_photon.ui.preview_restart"));

        this.timeline = new Timeline();

        this.windowTrackpad = new UITrackpad((value) ->
        {
            if (this.clock != null)
            {
                this.clock.setWindow(value.floatValue());
            }
        });
        this.windowTrackpad.limit(1D).integer();
        this.windowTrackpad.tooltip(L10n.lang("bbs_photon.ui.preview_window"));

        this.tickLabel = UI.label(L10n.lang("bbs_photon.ui.preview_tick"));
        this.tickTrackpad = new UITrackpad((value) ->
        {
            if (this.clock != null)
            {
                this.clock.setTime(value.floatValue());
            }
        });
        this.tickTrackpad.limit(0D).integer();

        this.playPause.relative(this).xy(0, 0).w(BUTTON_SIZE).h(BUTTON_SIZE);
        this.restart.relative(this).xy(BUTTON_SIZE + GAP, 0).w(BUTTON_SIZE).h(BUTTON_SIZE);
        this.timeline.relative(this).xy(TIMELINE_X, 0).w(1F, -(TIMELINE_X + WINDOW_WIDTH + GAP)).h(BUTTON_SIZE);
        this.windowTrackpad.relative(this).x(1F, -WINDOW_WIDTH).y(0).w(WINDOW_WIDTH).h(BUTTON_SIZE);
        this.tickLabel.relative(this).xy(0, SECOND_ROW_Y).w(TICK_LABEL_WIDTH).h(BUTTON_SIZE);
        this.tickTrackpad.relative(this).xy(TICK_LABEL_WIDTH + GAP, SECOND_ROW_Y).w(1F, -(TICK_LABEL_WIDTH + GAP)).h(BUTTON_SIZE);

        this.h(SECOND_ROW_Y + BUTTON_SIZE);
        this.add(this.playPause, this.restart, this.timeline, this.windowTrackpad, this.tickLabel, this.tickTrackpad);
    }

    public void setClock(PhotonPreviewClock clock)
    {
        this.clock = clock;
        this.timeline.clock = clock;
        this.timeline.scrubbing = false;

        if (clock != null)
        {
            this.tickTrackpad.setValue(clock.getTime());
            this.windowTrackpad.setValue(clock.getWindow());
        }
    }

    @Override
    public void render(UIContext context)
    {
        if (this.clock != null)
        {
            this.sync(this.tickTrackpad, this.clock.getTime());
            this.sync(this.windowTrackpad, this.clock.getWindow());
        }

        super.render(context);
    }

    /** Rewrites a field only when its tick changes, and never while the user types. */
    private void sync(UITrackpad trackpad, float value)
    {
        if (!trackpad.isFocused() && (int) trackpad.getValue() != (int) value)
        {
            trackpad.setValue(value);
        }
    }

    /** The scrub bar over the window: clicking or dragging pauses the clock and moves the playhead. */
    private static final class Timeline extends UIElement
    {
        private static final int BAR_HEIGHT = 12;
        private static final int PLAYHEAD_HALF_WIDTH = 1;

        private PhotonPreviewClock clock;
        private boolean scrubbing;

        @Override
        public void render(UIContext context)
        {
            if (this.clock != null)
            {
                if (this.scrubbing)
                {
                    this.seek(context);
                }

                float progress = this.clock.visibleTime() / this.clock.getWindow();
                int playhead = this.area.x + (int) (this.area.w * progress);
                int barTop = this.area.y + (this.area.h - BAR_HEIGHT) / 2;
                int barBottom = barTop + BAR_HEIGHT;

                context.batcher.box(this.area.x, barTop, this.area.ex(), barBottom, Colors.A50 | BBSSettings.primaryColor.get());
                context.batcher.box(this.area.x, barTop, playhead, barBottom, Colors.A100 | BBSSettings.primaryColor.get());
                context.batcher.box(playhead - PLAYHEAD_HALF_WIDTH, barTop, playhead + PLAYHEAD_HALF_WIDTH, barBottom, Colors.WHITE);
            }

            super.render(context);
        }

        @Override
        protected boolean subMouseClicked(UIContext context)
        {
            if (this.clock == null || context.mouseButton != 0 || !this.area.isInside(context))
            {
                return false;
            }

            this.scrubbing = true;
            this.clock.pause();
            this.seek(context);

            return true;
        }

        @Override
        protected boolean subMouseReleased(UIContext context)
        {
            if (this.scrubbing)
            {
                this.scrubbing = false;

                return true;
            }

            return super.subMouseReleased(context);
        }

        private void seek(UIContext context)
        {
            float fraction = MathUtils.clamp((context.mouseX - this.area.x) / (float) this.area.w, 0F, 1F);

            this.clock.setTime(fraction * this.clock.getWindow());
        }
    }
}
