package elgatopro300.bbsphoton.client.render.photon;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

final class NativePhotonTextures
{
    private NativePhotonTextures()
    {}

    static List<String> list()
    {
        List<String> locations = new ArrayList<>();

        for (ResourceLocation location : Minecraft.getInstance().getResourceManager()
            .listResources("textures", path -> path.getPath().endsWith(".png")).keySet())
        {
            locations.add(location.toString());
        }

        locations.sort(String::compareTo);

        return locations;
    }
}
