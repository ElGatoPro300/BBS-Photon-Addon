package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.text.UITextbox;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIMessageOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;

import java.util.List;

import elgatopro300.bbsphoton.client.render.PhotonFormRenderer;

/** How the effect runs in time: its clock, speed and seed, and the signals of its timeline. */
public class UIPhotonPlaybackPanel extends UIPhotonOptionsPanel
{
    private UITrackpad speed;
    private UITextbox seed;

    public UIPhotonPlaybackPanel(UIForm editor)
    {
        super(editor, "playback");
    }

    @Override
    protected void build()
    {
        this.timing();
        this.seed();
        this.advanced();
        this.updateEnabled();
    }

    private void timing()
    {
        UIElement fields = this.group(key("playback"), "timing");
        UIToggle sync = this.toggle(key("film_sync"), this.form.filmSync, this::updateEnabled);

        sync.tooltip(key("film_sync_help"));
        this.speed = this.trackpad(this.form.speed, () -> {});

        fields.add(sync, this.toggle(key("speed_override"), this.form.speedOverride, this::updateEnabled));
        this.field(fields, key("speed"), this.speed);
        this.field(fields, key("offset"), this.trackpad(this.form.startOffset, () -> {}));
    }

    private void seed()
    {
        UIElement fields = this.group(key("seed"), "seed");
        UIToggle fixed = this.toggle(key("fixed_seed"), this.form.fixedSeed, this::updateEnabled);

        fixed.tooltip(key("seed_help"));
        this.seed = new UITextbox(32, value ->
        {
            try
            {
                this.form.seed.set(Long.parseLong(value));
            }
            catch (NumberFormatException e)
            {
                /* Keep the last valid seed while editing. */
            }
        });
        this.seed.setText(this.form.seed.get().toString());

        fields.add(fixed);
        this.field(fields, key("seed"), this.seed);
    }

    private void advanced()
    {
        UIElement fields = this.foldedGroup(key("advanced"), "signals");
        UIToggle signals = this.toggle(key("signals"), this.form.signals, () -> {});

        signals.tooltip(key("signals_help"));
        fields.add(signals, new UIButton(key("diagnostics"), button -> this.openDiagnostics()));
    }

    /** Only what has an effect can be edited: the seed is also the one of the film sync, whose playbacks must be equal. */
    private void updateEnabled()
    {
        this.speed.setEnabled(this.form.speedOverride.get());
        this.seed.setEnabled(this.form.fixedSeed.get() || this.form.filmSync.get());
    }

    private void openDiagnostics()
    {
        PhotonFormRenderer renderer = (PhotonFormRenderer) FormUtilsClient.getRenderer(this.form);
        List<String> rows = renderer.diagnostics();
        IKey message = rows.isEmpty() ? key("no_diagnostics") : IKey.constant(String.join("\n", rows));

        UIOverlay.addOverlay(this.getContext(), new UIMessageOverlayPanel(key("diagnostics"), message), 0.8F, 0.8F);
    }
}
