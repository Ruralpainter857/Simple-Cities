package net.purple_network.simplecities.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * GPU element render state for drawing antialiased SDF rounded rectangles.
 *
 * <p>Positions are transformed through the current GUI pose matrix, with the
 * corner radius encoded into {@code Position.z} and normalized coordinates
 * into {@code UV0} for the fragment shader SDF evaluation.
 */

public record RoundedQuadRenderState(
        Matrix4f pose,
        int x,
        int y,
        int width,
        int height,
        float radius,
        int col1,
        int col2
) {
    public void setupVertices(VertexConsumer consumer) {
        Vector3f temp = new Vector3f();

        // Top-left
        pose.transformPosition(x, y, 0, temp);
        consumer.addVertex(temp.x, temp.y, radius)
                .setUv(0F, 0F)
                .setColor(col1);

        // Bottom-left
        pose.transformPosition(x, y + height, 0, temp);
        consumer.addVertex(temp.x, temp.y, radius)
                .setUv(0F, 1F)
                .setColor(col2);

        // Bottom-right
        pose.transformPosition(x + width, y + height, 0, temp);
        consumer.addVertex(temp.x, temp.y, radius)
                .setUv(1F, 1F)
                .setColor(col2);

        // Top-right
        pose.transformPosition(x + width, y, 0, temp);
        consumer.addVertex(temp.x, temp.y, radius)
                .setUv(1F, 0F)
                .setColor(col1);
    }
}

