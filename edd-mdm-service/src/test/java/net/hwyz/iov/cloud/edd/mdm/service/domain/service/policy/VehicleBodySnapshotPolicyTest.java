package net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyDimensions;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 车体图资源包快照与包内路径策略单元测试（MDM-DSN-CR-042 §3.5、§4.4、§10.4）
 *
 * @author hwyz_leo
 */
@DisplayName("资源包快照摘要与包内路径安全")
class VehicleBodySnapshotPolicyTest {

    private final VehicleBodySnapshotPolicy policy = new VehicleBodySnapshotPolicy();

    @Test
    @DisplayName("快照摘要与资源顺序无关且对版本/对象/ETag 敏感")
    void snapshotHashIsOrderInsensitiveAndContentSensitive() {
        VehicleBodyAsset first = asset(1L, 2, "OBJ-1", "ETAG-1");
        VehicleBodyAsset second = asset(2L, 1, "OBJ-2", "ETAG-2");
        String hash = policy.snapshotHash(List.of(first, second));

        assertEquals(hash, policy.snapshotHash(List.of(second, first)));
        assertNotEquals(hash, policy.snapshotHash(List.of(asset(1L, 3, "OBJ-1", "ETAG-1"), second)));
        assertNotEquals(hash, policy.snapshotHash(List.of(asset(1L, 2, "OBJ-9", "ETAG-1"), second)));
        assertNotEquals(hash, policy.snapshotHash(List.of(asset(1L, 2, "OBJ-1", "ETAG-9"), second)));
        assertEquals(64, hash.length());
    }

    @Test
    @DisplayName("包内路径使用 assets/{assetId}-{assetVersion}.{verifiedExt}")
    void packagePathUsesSystemGeneratedPath() {
        assertEquals("assets/7-3.jpg", policy.packagePath(7L, 3, "image/jpeg"));
        assertEquals("assets/7-3.png", policy.packagePath(7L, 3, "image/png"));
        assertEquals("assets/7-3.webp", policy.packagePath(7L, 3, "image/webp"));
        assertEquals("manifest.json", policy.manifestPath());
        assertThrows(IllegalArgumentException.class, () -> policy.packagePath(7L, 3, "image/svg+xml"));
        assertThrows(IllegalArgumentException.class, () -> policy.packagePath(null, 3, "image/png"));
    }

    @Test
    @DisplayName("拒绝绝对路径、..、反斜杠、控制字符与超长片段")
    void requireSafeRelativePathRejectsUnsafeInput() {
        assertEquals("assets/1-1.jpg", policy.requireSafeRelativePath("assets/1-1.jpg"));
        assertThrows(IllegalArgumentException.class, () -> policy.requireSafeRelativePath("../../etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> policy.requireSafeRelativePath("/etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> policy.requireSafeRelativePath("\\windows\\system32"));
        assertThrows(IllegalArgumentException.class, () -> policy.requireSafeRelativePath("assets/a\\b.jpg"));
        assertThrows(IllegalArgumentException.class, () -> policy.requireSafeRelativePath("assets/a\u0001b.jpg"));
        assertThrows(IllegalArgumentException.class, () -> policy.requireSafeRelativePath("C:/temp/a.jpg"));
        assertThrows(IllegalArgumentException.class, () -> policy.requireSafeRelativePath("assets//a.jpg"));
        assertThrows(IllegalArgumentException.class, () -> policy.requireSafeRelativePath(" "));
        assertFalse(policy.requireSafeRelativePath("assets/1-1.jpg").contains(".."));
    }

    private VehicleBodyAsset asset(Long id, int version, String objectId, String etag) {
        VehicleBodyDimensions dimensions = VehicleBodyDimensions.of("MODEL_A", null, "OC_EXT_BODY_COLOR_BLACK",
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0);
        return VehicleBodyAsset.builder()
                .id(id)
                .version(version)
                .currentObjectId(objectId)
                .currentEtag(etag)
                .dimensionHash(dimensions.hash())
                .build();
    }

}
