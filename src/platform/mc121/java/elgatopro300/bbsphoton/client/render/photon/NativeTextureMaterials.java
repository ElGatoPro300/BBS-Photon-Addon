package elgatopro300.bbsphoton.client.render.photon;

import com.lowdragmc.lowdraglib2.math.HDRColor;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.SpriteMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.TextureMaterial;

import elgatopro300.bbsphoton.forms.PhotonMaterialDescriptor;
import elgatopro300.bbsphoton.forms.PhotonMaterialKind;
import elgatopro300.bbsphoton.forms.PhotonMaterialValue;

/**
 * Describes the texture and sprite materials. A texture material exposes its texture, HDR colour and
 * discard threshold through public accessors; a sprite material only exposes its sprite location (its HDR
 * colour and threshold have no public accessor, so they are reported as unsupported).
 */
final class NativeTextureMaterials
{
    static final String VARIABLE_TEXTURE = "texture";
    static final String VARIABLE_HDR = "hdr";
    static final String VARIABLE_DISCARD = "discard_threshold";
    static final String VARIABLE_SPRITE = "sprite";

    private NativeTextureMaterials()
    {}

    static void describeTexture(TextureMaterial material, NativePhotonMaterials.Slot slot, NativePhotonMaterials.Sink sink)
    {
        String texture = material.getTexture() == null ? "" : material.getTexture().toString();
        String label = slot.label(texture);
        HDRColor hdr = material.getHdr();

        sink.add(descriptor(slot, label, VARIABLE_TEXTURE, PhotonMaterialValue.text(PhotonMaterialKind.TEXTURE, texture)));

        if (hdr != null)
        {
            sink.add(descriptor(slot, label, VARIABLE_HDR,
                PhotonMaterialValue.numbers(PhotonMaterialKind.HDR_COLOR, hdr.baseARGB(), hdr.getIntensity())));
        }

        sink.add(descriptor(slot, label, VARIABLE_DISCARD,
            PhotonMaterialValue.numbers(PhotonMaterialKind.FLOAT, material.getDiscardThreshold())));
    }

    static void describeSprite(SpriteMaterial material, NativePhotonMaterials.Slot slot, NativePhotonMaterials.Sink sink)
    {
        String sprite = material.spriteLocation == null ? "" : material.spriteLocation.toString();

        sink.add(descriptor(slot, slot.label(sprite), VARIABLE_SPRITE, PhotonMaterialValue.text(PhotonMaterialKind.TEXTURE, sprite)));
        sink.unsupported(slot, VARIABLE_HDR, "no_public_accessor");
        sink.unsupported(slot, VARIABLE_DISCARD, "no_public_accessor");
    }

    private static PhotonMaterialDescriptor descriptor(NativePhotonMaterials.Slot slot, String label, String variable, PhotonMaterialValue value)
    {
        return new PhotonMaterialDescriptor(slot.target(), slot.objectName(), slot.slot(), slot.materialType(), label, variable, value);
    }
}
