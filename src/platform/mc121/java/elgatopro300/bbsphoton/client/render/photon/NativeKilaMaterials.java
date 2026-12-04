package elgatopro300.bbsphoton.client.render.photon;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

import com.lowdragmc.lowdraglib2.math.HDRColor;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.kila.KilaDriver;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.kila.KilaMaterial;

import elgatopro300.bbsphoton.forms.PhotonMaterialDescriptor;
import elgatopro300.bbsphoton.forms.PhotonMaterialKind;
import elgatopro300.bbsphoton.forms.PhotonMaterialValue;

/**
 * Kila materials: a curated set of their values (surface colours and strengths, and the main numbers of
 * the dissolve, fresnel, distortion, ramp, vertex offset and screen distortion modules). Kila keeps them in
 * public fields and stages them as uniforms at every draw, so the instance's copy is written directly.
 * Only values that change no program variant are exposed: module switches, textures and modes stay in
 * Photon. A module's variables are listed only while the module is on.
 */
final class NativeKilaMaterials
{
    private static final List<Field> FIELDS = List.of(
        hdr("color", material -> true, material -> material.color, (material, color) -> material.color = color),
        hdr("back_color", material -> material.doubleSided, material -> material.backColor, (material, color) -> material.backColor = color),
        hdr("emission", material -> true, material -> material.emission, (material, color) -> material.emission = color),
        driver("alpha", material -> true, material -> material.alpha),
        driver("intensity", material -> true, material -> material.intensity),
        number("alpha_clip", material -> true, material -> material.alphaClip, (material, value) -> material.alphaClip = value),
        driver("main.offset_u", material -> material.main.isEnable(), material -> material.main.offsetU),
        driver("main.offset_v", material -> material.main.isEnable(), material -> material.main.offsetV),
        driver("dissolve.progress", material -> material.dissolve.isEnable(), material -> material.dissolve.progress),
        driver("dissolve.edge_width", material -> material.dissolve.isEnable(), material -> material.dissolve.edgeWidth),
        number("dissolve.softness", material -> material.dissolve.isEnable(), material -> material.dissolve.softness, (material, value) -> material.dissolve.softness = value),
        hdr("dissolve.edge_color", material -> material.dissolve.isEnable(), material -> material.dissolve.edgeColor, (material, color) -> material.dissolve.edgeColor = color),
        driver("fresnel.strength", material -> material.fresnel.isEnable(), material -> material.fresnel.strength),
        number("fresnel.power", material -> material.fresnel.isEnable(), material -> material.fresnel.power, (material, value) -> material.fresnel.power = value),
        hdr("fresnel.color", material -> material.fresnel.isEnable(), material -> material.fresnel.color, (material, color) -> material.fresnel.color = color),
        driver("distortion.strength", material -> material.distortion.isEnable(), material -> material.distortion.strength),
        driver("ramp.offset", material -> material.ramp.isEnable(), material -> material.ramp.offset),
        number("ramp.intensity", material -> material.ramp.isEnable(), material -> material.ramp.intensity, (material, value) -> material.ramp.intensity = value),
        driver("vertex_offset.strength", material -> material.vertexOffset.isEnable(), material -> material.vertexOffset.strength),
        driver("screen_distortion.strength", material -> material.screenDistortion.isEnable(), material -> material.screenDistortion.strength));

    private NativeKilaMaterials()
    {}

    static void describe(KilaMaterial material, NativePhotonMaterials.Slot slot, NativePhotonMaterials.Sink sink)
    {
        String label = slot.label("kila");

        for (Field field : FIELDS)
        {
            if (field.active().test(material))
            {
                sink.add(new PhotonMaterialDescriptor(slot.target(), slot.objectName(), slot.slot(), slot.materialType(),
                    label, field.name(), field.get().apply(material)));
            }
        }
    }

    /** Every curated value of the copy: the enabled one when given, else the original's. */
    static void write(KilaMaterial copy, KilaMaterial raw, Map<String, PhotonMaterialValue> values)
    {
        for (Field field : FIELDS)
        {
            PhotonMaterialValue value = values.get(field.name());

            if (value != null && value.kind() == field.kind())
            {
                field.set().accept(copy, value);
            }
            else
            {
                field.restore().accept(copy, raw);
            }
        }
    }

    private static Field hdr(String name, Predicate<KilaMaterial> active, Function<KilaMaterial, HDRColor> get, BiConsumer<KilaMaterial, HDRColor> set)
    {
        /* Restoring copies the original colour object, so its float channels are not rounded to 8 bits */
        return new Field(name, PhotonMaterialKind.HDR_COLOR, active,
            material -> PhotonMaterialValue.numbers(PhotonMaterialKind.HDR_COLOR, get.apply(material).baseARGB(), get.apply(material).getIntensity()),
            (material, value) -> set.accept(material, HDRColor.fromARGB((int) Math.round(value.number(0))).withIntensity((float) value.number(1))),
            (copy, raw) -> set.accept(copy, get.apply(raw).copy()));
    }

    /** A driver's base value; when particle data drives it, this is the value its scale applies to. */
    private static Field driver(String name, Predicate<KilaMaterial> active, Function<KilaMaterial, KilaDriver> get)
    {
        return new Field(name, PhotonMaterialKind.FLOAT, active,
            material -> PhotonMaterialValue.numbers(PhotonMaterialKind.FLOAT, get.apply(material).value),
            (material, value) -> get.apply(material).value = (float) value.number(0),
            (copy, raw) -> get.apply(copy).value = get.apply(raw).value);
    }

    private static Field number(String name, Predicate<KilaMaterial> active, Function<KilaMaterial, Float> get, BiConsumer<KilaMaterial, Float> set)
    {
        return new Field(name, PhotonMaterialKind.FLOAT, active,
            material -> PhotonMaterialValue.numbers(PhotonMaterialKind.FLOAT, get.apply(material)),
            (material, value) -> set.accept(material, (float) value.number(0)),
            (copy, raw) -> set.accept(copy, get.apply(raw)));
    }

    /** One curated value: its name, kind, whether it is shown, how to read and write it, how to restore it. */
    private record Field(String name, PhotonMaterialKind kind, Predicate<KilaMaterial> active,
        Function<KilaMaterial, PhotonMaterialValue> get, BiConsumer<KilaMaterial, PhotonMaterialValue> set,
        BiConsumer<KilaMaterial, KilaMaterial> restore)
    {}
}
