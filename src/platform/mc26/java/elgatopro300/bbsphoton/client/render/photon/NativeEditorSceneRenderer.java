package elgatopro300.bbsphoton.client.render.photon;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import org.joml.Matrix4f;

import com.lowdragmc.photon.client.PhotonParticleManager;

/**
 * Draws the editor scene on 26.1. The manager there is drawn through a render state ({@code SubmitNodeStorage},
 * {@code CameraRenderState}, {@code Frustum}) and not through a pose stack, so it needs its own implementation;
 * until then the scene is not drawn on this target.
 */
final class NativeEditorSceneRenderer
{
    static void dropLeftovers()
    {}

    /** On 26.1 the manager takes a client level, which the private world is not: it keeps the one of the game. */
    static void attach(PhotonParticleManager manager, Level level)
    {
        manager.setLevel(Minecraft.getInstance().level);
    }

    void render(PhotonParticleManager manager, Matrix4f view, double x, double y, double z)
    {}
}
