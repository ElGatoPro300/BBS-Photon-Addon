package elgatopro300.bbsphoton.forms;

import java.util.Arrays;
import java.util.Objects;

/**
 * An immutable snapshot of one material entry's value: the numbers of its components in track order or its
 * text. Numbers are doubles so that ints and ARGB colours are carried exactly next to floats. Compared by
 * content, so the runtime can touch a material only when a value really changed.
 */
public record PhotonMaterialValue(PhotonMaterialKind kind, double[] numbers, String text)
{
    public static PhotonMaterialValue text(PhotonMaterialKind kind, String text)
    {
        return new PhotonMaterialValue(kind, new double[0], text);
    }

    public static PhotonMaterialValue numbers(PhotonMaterialKind kind, double... numbers)
    {
        return new PhotonMaterialValue(kind, numbers, "");
    }

    public PhotonMaterialValue
    {
        Objects.requireNonNull(kind, "Kind");
        numbers = numbers == null ? new double[0] : numbers.clone();
        text = text == null ? "" : text;
    }

    @Override
    public double[] numbers()
    {
        return this.numbers.clone();
    }

    public double number(int index)
    {
        return index >= 0 && index < this.numbers.length ? this.numbers[index] : 0D;
    }

    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
        {
            return true;
        }

        if (!(obj instanceof PhotonMaterialValue other))
        {
            return false;
        }

        return this.kind == other.kind && Arrays.equals(this.numbers, other.numbers) && this.text.equals(other.text);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(this.kind, Arrays.hashCode(this.numbers), this.text);
    }

    @Override
    public String toString()
    {
        return this.kind + (this.kind.text ? "[" + this.text + "]" : Arrays.toString(this.numbers));
    }
}
