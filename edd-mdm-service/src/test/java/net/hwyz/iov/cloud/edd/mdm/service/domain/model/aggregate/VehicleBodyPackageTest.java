package net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate;

import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackagePublishConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 车体图资源包聚合状态机单元测试（MDM-DSN-CR-042 §3.5）
 *
 * @author hwyz_leo
 */
@DisplayName("资源包 GENERATING/READY/FAILED 状态机")
class VehicleBodyPackageTest {

    private static final String OPERATOR = "tester";

    @Test
    @DisplayName("创建即 GENERATING 并占用活动作用域")
    void createGenerating() {
        VehicleBodyPackage pkg = generating();
        assertEquals(VehicleBodyPackageStatus.GENERATING, pkg.getStatus());
        assertEquals(pkg.getScopeHash(), pkg.getActiveScopeHash());
        assertTrue(pkg.isGenerating());
        assertNull(pkg.getOssObjectId());
    }

    @Test
    @DisplayName("置 READY 写入 OSS 引用与摘要、释放活动作用域并回填逐文件摘要")
    void markReadyReleasesActiveScope() {
        VehicleBodyPackage pkg = generating();
        pkg.addItem(item(1L));
        pkg.addItem(item(2L));

        pkg.markReady(uploaded("OBJ-PKG", "KEY-PKG", 4096L), 4096L, "sha256-package", "sha256-manifest",
                Map.of(1L, "sha256-a", 2L, "sha256-b"), OPERATOR);

        assertEquals(VehicleBodyPackageStatus.READY, pkg.getStatus());
        assertNull(pkg.getActiveScopeHash());
        assertEquals("OBJ-PKG", pkg.getOssObjectId());
        assertEquals("sha256-package", pkg.getSha256());
        assertEquals("sha256-manifest", pkg.getManifestSha256());
        assertNotNull(pkg.getPublishedAt());
        assertEquals("sha256-a", pkg.getItems().get(0).getFileSha256());
        assertEquals("sha256-b", pkg.getItems().get(1).getFileSha256());
    }

    @Test
    @DisplayName("置 READY 要求对象已核验 UPLOADED")
    void markReadyRequiresUploadedObject() {
        VehicleBodyPackage pkg = generating();
        assertThrows(VehicleBodyPackagePublishConflictException.class,
                () -> pkg.markReady(VehicleBodyPackageObject.builder().objectId("OBJ").objectKey("KEY")
                        .sizeBytes(1L).status("FAILED").build(), 1L, "sha", "manifest", Map.of(), OPERATOR));
        assertThrows(VehicleBodyPackagePublishConflictException.class,
                () -> pkg.markReady(null, 1L, "sha", "manifest", Map.of(), OPERATOR));
    }

    @Test
    @DisplayName("置 FAILED 保留稳定原因并释放活动作用域")
    void markFailedKeepsReason() {
        VehicleBodyPackage pkg = generating();
        pkg.markFailed("OSS_UNAVAILABLE", OPERATOR);
        assertEquals(VehicleBodyPackageStatus.FAILED, pkg.getStatus());
        assertEquals("OSS_UNAVAILABLE", pkg.getFailureReason());
        assertNull(pkg.getActiveScopeHash());
    }

    @Test
    @DisplayName("空白失败原因回退为 BUILD_FAILED")
    void markFailedDefaultsReason() {
        VehicleBodyPackage pkg = generating();
        pkg.markFailed(" ", OPERATOR);
        assertEquals("BUILD_FAILED", pkg.getFailureReason());
    }

    @Test
    @DisplayName("READY/FAILED 为终态，不允许再次变更")
    void terminalStatesAreImmutable() {
        VehicleBodyPackage ready = generating();
        ready.markReady(uploaded("OBJ", "KEY", 10L), 10L, "sha", "manifest", Map.of(), OPERATOR);
        assertThrows(VehicleBodyPackagePublishConflictException.class, () -> ready.markFailed("X", OPERATOR));
        assertThrows(VehicleBodyPackagePublishConflictException.class,
                () -> ready.markReady(uploaded("OBJ2", "KEY2", 10L), 10L, "sha", "manifest", Map.of(), OPERATOR));

        VehicleBodyPackage failed = generating();
        failed.markFailed("X", OPERATOR);
        assertThrows(VehicleBodyPackagePublishConflictException.class,
                () -> failed.markReady(uploaded("OBJ", "KEY", 10L), 10L, "sha", "manifest", Map.of(), OPERATOR));
    }

    private VehicleBodyPackage generating() {
        return VehicleBodyPackage.createGenerating("PKG-1", "SCOPE-1", "REQ-1", "MODEL_A",
                "OC_EXT_BODY_COLOR_BLACK", 1L, "SNAPSHOT-1", OPERATOR);
    }

    private VehicleBodyPackageItem item(Long assetId) {
        return VehicleBodyPackageItem.builder()
                .packageId("PKG-1")
                .assetId(assetId)
                .assetVersion(2)
                .packagePath("assets/" + assetId + "-2.jpg")
                .contentType("image/jpeg")
                .sizeBytes(1024L)
                .sortOrder(0)
                .rowVersion(0)
                .rowValid(true)
                .build();
    }

    private VehicleBodyPackageObject uploaded(String objectId, String objectKey, Long sizeBytes) {
        return VehicleBodyPackageObject.builder()
                .objectId(objectId)
                .objectKey(objectKey)
                .sizeBytes(sizeBytes)
                .sha256Hex("sha256-package")
                .etag("etag")
                .contentType("application/zip")
                .status("UPLOADED")
                .build();
    }

}
