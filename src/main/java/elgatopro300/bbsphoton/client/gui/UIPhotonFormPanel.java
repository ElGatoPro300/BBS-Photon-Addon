package elgatopro300.bbsphoton.client.gui;

import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.text.UITextbox;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIListOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIMessageOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import elgatopro300.bbsphoton.client.render.PhotonFormRenderer;
import elgatopro300.bbsphoton.client.render.photon.PhotonSignalCatalog;

/** The first tab: which effect is played and how it runs in time (its clock, speed and seed, and the signals of its timeline). */
public class UIPhotonFormPanel extends UIPhotonOptionsPanel
{
    private UITrackpad speed;
    private UITextbox seed;

    private static IKey uiKey(String key)
    {
        return L10n.lang("bbs_photon.ui." + key);
    }

    private static String signalRow(PhotonSignalCatalog.SignalInfo signal)
    {
        String name = signal.channel().isBlank() ? signal.name() : PhotonObjectNames.join(signal.channel(), signal.name());
        String tick = signal.time() == Math.rint(signal.time()) ? Long.toString((long) signal.time()) : String.format(Locale.ROOT, "%.1f", signal.time());

        return key("signal_row").format(name, tick).get();
    }

    private static UIIcon folder(IKey tooltip, Supplier<File> folder)
    {
        UIIcon icon = new UIIcon(Icons.FOLDER, button -> PhotonFxDiscovery.openFolder(folder.get()));

        icon.tooltip(tooltip);

        return icon;
    }

    public UIPhotonFormPanel(UIForm editor)
    {
        super(editor, "effect");
    }

    @Override
    protected void build()
    {
        this.effect();
        this.playback();
        this.advanced();
        this.updateEnabled();
    }

    private void effect()
    {
        UIElement fields = this.group(uiKey("effect"), "effect");
        UIToggle paused = this.toggle(uiKey("paused"), this.form.paused, () -> {});

        paused.tooltip(uiKey("paused_help"));
        fields.add(this.picker(this.form.photon_fx.get(), uiKey("pick_effect"), this::openPicker), paused);
    }

    /** The tab is built again on its own once the effect is another one. */
    private void openPicker()
    {
        UIListOverlayPanel panel = new UIListOverlayPanel(uiKey("select_effect"), this.form.photon_fx::set);

        panel.icons.add(folder(uiKey("open_fx_folder"), PhotonFxDiscovery::getLooseFxDir));
        panel.icons.add(folder(uiKey("open_fxpack_folder"), PhotonFxDiscovery::getFxPacksDir));
        panel.addValues(PhotonFxDiscovery.listEffectIds());
        panel.setValue(this.form.photon_fx.get());
        UIOverlay.addOverlay(this.getContext(), panel, 0.5F, 0.7F);
    }

    private void playback()
    {
        UIElement fields = this.group(key("playback"), "playback");
        UIToggle sync = this.toggle(key("film_sync"), this.form.filmSync, this::updateEnabled);
        UIToggle fixed = this.toggle(key("fixed_seed"), this.form.fixedSeed, this::updateEnabled);

        sync.tooltip(key("film_sync_help"));
        fixed.tooltip(key("seed_help"));
        this.speed = this.trackpad(this.form.speed, () -> {});
        this.seed = this.seedBox();

        fields.add(sync, this.toggle(key("speed_override"), this.form.speedOverride, this::updateEnabled));
        this.field(fields, key("speed"), this.speed);
        this.field(fields, key("offset"), this.trackpad(this.form.startOffset, () -> {}));
        fields.add(fixed);
        this.field(fields, key("seed"), this.seed);
    }

    private UITextbox seedBox()
    {
        UITextbox box = new UITextbox(32, value ->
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

        box.setText(this.form.seed.get().toString());

        return box;
    }

    private void advanced()
    {
        UIElement fields = this.foldedGroup(key("advanced"), "advanced");

        if (!this.form.photon_fx.get().isBlank())
        {
            this.signals(fields);
        }

        fields.add(new UIButton(key("diagnostics"), button -> this.openDiagnostics()));
    }

    /** What the effect gives and when, with the switch to give it to other mods, which is of no use for an effect without signals. */
    private void signals(UIElement fields)
    {
        List<PhotonSignalCatalog.SignalInfo> signals = PhotonSignalCatalog.inspect(this.form.photon_fx.get());

        if (signals.isEmpty())
        {
            fields.add(help(key("signals_none")));

            return;
        }

        UIToggle share = this.toggle(key("signals"), this.form.signals, () -> {});
        List<String> rows = signals.stream().map(UIPhotonFormPanel::signalRow).toList();

        share.tooltip(key("signals_help"));
        fields.add(share);
        this.field(fields, key("signals_list"), help(IKey.constant(String.join("\n", rows))));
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
