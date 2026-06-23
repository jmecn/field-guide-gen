package team.terrafirmgreg.fieldguide.render;

import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.render3d.math.Quaternion;
import team.terrafirmgreg.fieldguide.render3d.math.Vector3f;
import team.terrafirmgreg.fieldguide.render3d.scene.Node;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VariantRotationUtilTest {

    @Test
    void yRotationUsesBlockCenterPivot() {
        Vector3f tip = new Vector3f(1f, 0.5f, 0.5f);
        Quaternion rotation = VariantRotationUtil.rotationFromDegrees(0, 180, 0);

        Vector3f centered = tip.subtract(new Vector3f(0.5f, 0.5f, 0.5f), new Vector3f());
        Vector3f rotated = rotation.mult(centered, new Vector3f());
        rotated.addLocal(new Vector3f(0.5f, 0.5f, 0.5f));

        assertEquals(0f, rotated.x, 1e-5f);
        assertEquals(0.5f, rotated.y, 1e-5f);
        assertEquals(0.5f, rotated.z, 1e-5f);
    }

    @Test
    void applyBlockVariantRotationPreservesPivotOffsetOnNode() {
        Node node = new Node();
        VariantRotationUtil.applyBlockVariantRotation(node, 0, 90, 0);

        Vector3f pivot = new Vector3f(0.5f, 0.5f, 0.5f);
        Vector3f transformed = node.getLocalTransform().transformVector(pivot, new Vector3f());
        assertEquals(0.5f, transformed.x, 1e-5f);
        assertEquals(0.5f, transformed.y, 1e-5f);
        assertEquals(0.5f, transformed.z, 1e-5f);
    }
}
