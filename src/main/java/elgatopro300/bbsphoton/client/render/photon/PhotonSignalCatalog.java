package elgatopro300.bbsphoton.client.render.photon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.timeline.Signal;
import com.lowdragmc.photon.client.fx.timeline.SignalTrack;
import com.lowdragmc.photon.client.fx.timeline.Track;

/** Reads the signals authored in the timeline of an effect, without playing it. */
public final class PhotonSignalCatalog
{
    private PhotonSignalCatalog()
    {}

    /** The signals the effect gives, in the order it does; the ones of muted tracks are never given. */
    public static List<SignalInfo> inspect(String effectId)
    {
        List<SignalInfo> signals = new ArrayList<>();
        FX fx = effectId.isBlank() ? null : NativePhotonAssets.effect(effectId);

        if (fx == null)
        {
            return signals;
        }

        for (Track track : fx.getFxData().timeline().leafTracks(false))
        {
            if (track instanceof SignalTrack signalTrack)
            {
                for (Signal signal : signalTrack.signals())
                {
                    signals.add(new SignalInfo(track.displayName(), signal.name(), signal.time()));
                }
            }
        }

        signals.sort(Comparator.comparingDouble(SignalInfo::time));

        return signals;
    }

    /** @param channel the name of the track the signal is on, which may be empty */
    public record SignalInfo(String channel, String name, double time)
    {}
}
