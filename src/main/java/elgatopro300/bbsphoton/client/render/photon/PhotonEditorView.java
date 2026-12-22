package elgatopro300.bbsphoton.client.render.photon;

import org.joml.Matrix4f;

/**
 * The camera of the form editor viewport that the editor scene is drawn with.
 *
 * @param view       the rotation of the camera, without its position
 * @param projection the projection of the viewport
 * @param pitch      radians, as the editor camera keeps them
 * @param yaw        radians, as the editor camera keeps them (the vanilla yaw is this minus half a turn)
 */
public record PhotonEditorView(Matrix4f view, Matrix4f projection, double x, double y, double z, float pitch, float yaw)
{}
