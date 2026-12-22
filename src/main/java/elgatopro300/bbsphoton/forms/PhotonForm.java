package elgatopro300.bbsphoton.forms;

import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueLong;

public class PhotonForm extends Form
{
    public final ValueString photon_fx = new ValueString("photon_fx", "");
    public final ValueBoolean paused = new ValueBoolean("paused", false);
    public final PhotonValueList<PhotonBinding> parameters = PhotonLists.create("photon_parameters", PhotonBinding::new);
    public final PhotonValueList<PhotonAnchor> anchors = PhotonLists.create("photon_anchors", PhotonAnchor::new);
    public final ValueBoolean filmSync = new ValueBoolean("photon_film_sync", true);
    public final ValueBoolean speedOverride = new ValueBoolean("photon_speed_override", false);
    public final ValueFloat speed = new ValueFloat("photon_speed", 1F, 0F, 16F);
    public final ValueFloat startOffset = new ValueFloat("photon_start_offset", 0F, 0F, Float.MAX_VALUE);
    public final ValueBoolean fixedSeed = new ValueBoolean("photon_fixed_seed", false);
    public final ValueLong seed = new ValueLong("photon_seed", 0L);
    public final ValueBoolean signals = new ValueBoolean("photon_signals", false);
    public final ValueBoolean postEnabled = new ValueBoolean("photon_post_enabled", false);
    public final ValueString postEffect = new ValueString("photon_post_effect", "");
    public final ValueFloat postWeight = new ValueFloat("photon_post_weight", 1F, 0F, 1F);
    public final PhotonValueList<PhotonBinding> postParameters = PhotonLists.create("photon_post_parameters", PhotonBinding::new);
    public final PhotonValueList<PhotonMaterialEntry> materials = PhotonLists.create("photon_materials", PhotonMaterialEntry::new);

    public PhotonForm()
    {
        super();
        
        this.add(this.photon_fx);
        this.add(this.paused);
        this.add(this.parameters);
        this.add(this.anchors);
        this.add(this.filmSync);
        this.add(this.speedOverride);
        this.add(this.speed);
        this.add(this.startOffset);
        this.add(this.fixedSeed);
        this.add(this.seed);
        /* A switch for other mods, not something to animate */
        this.add(this.signals.invisible());
        this.add(this.postEnabled);
        this.add(this.postEffect);
        this.add(this.postWeight);
        this.add(this.postParameters);
        this.add(this.materials);
    }

    /**
     * The preview of a Photon form in the form editor runs on the preview clock of the editor: the player can play, pause
     * and move it to see the effect at a given time, and it plays as soon as the editor opens. No {@code @Override}: hosts
     * older than CML 3.0 beta 16 have no such method on Form and simply never ask.
     */
    public boolean playsOnPreviewClock()
    {
        return true;
    }

    @Override
    public String getDefaultDisplayName()
    {
        String fx = this.photon_fx.get();

        return fx == null || fx.isEmpty() ? "bbs:photon" : fx;
    }
}
