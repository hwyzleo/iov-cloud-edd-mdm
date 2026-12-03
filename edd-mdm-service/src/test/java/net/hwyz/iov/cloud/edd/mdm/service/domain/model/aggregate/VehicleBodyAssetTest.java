package net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate;

import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetFileInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyAssetStateInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyStateOrRoleInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyDimensions;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyImageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyUploadStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 车型车体图资源聚合单元测试（MDM-DSN-CR-042 §3.1、§10.1 / US-138）
 *
 * @author hwyz_leo
 */
@DisplayName("车体图资源聚合生命周期与上传规则")
class VehicleBodyAssetTest {

    private static final String OPERATOR = "tester";

    @Test
    @DisplayName("创建草稿：状态 DRAFT、上传 PENDING、无 current 对象、版本 1")
    void createDraft() {
        VehicleBodyAsset asset = draft();
        assertEquals(VehicleBodyAssetStatus.DRAFT, asset.getStatus());
        assertEquals(VehicleBodyUploadStatus.PENDING, asset.getUploadStatus());
        assertNull(asset.getCurrentObjectId());
        assertEquals(1, asset.getVersion());
        assertFalse(asset.isPreviewable());
        assertEquals("LOCAL", asset.getSourceSystem());
        assertEquals("LOCAL", asset.getIngestionChannel());
        assertEquals(64, asset.getDimensionHash().length());
    }

    @Test
    @DisplayName("仅支持 JPEG/PNG/WebP 且大小不超过 10 MiB")
    void createDraftValidatesFileDeclaration() {
        assertThrows(VehicleBodyAssetFileInvalidException.class, () -> VehicleBodyAsset.createDraft(dimensions(),
                "a.svg", "image/svg+xml", 1024L, null, null, null, OPERATOR));
        assertThrows(VehicleBodyAssetFileInvalidException.class, () -> VehicleBodyAsset.createDraft(dimensions(),
                "a.jpg", "image/jpeg", 0L, null, null, null, OPERATOR));
        assertThrows(VehicleBodyAssetFileInvalidException.class, () -> VehicleBodyAsset.createDraft(dimensions(),
                "a.jpg", "image/jpeg", 10485761L, null, null, null, OPERATOR));
        VehicleBodyAsset ok = VehicleBodyAsset.createDraft(dimensions(), "a.webp", "image/webp",
                10485760L, null, null, null, OPERATOR);
        assertEquals("image/webp", ok.getPendingContentType());
    }

    @Test
    @DisplayName("上传票据只落对象标识与过期时间，不保存预签名 URL")
    void attachPendingUploadStoresNoUrl() {
        VehicleBodyAsset asset = draft();
        asset.attachPendingUpload(ticket("OBJ-1", "KEY-1"), OPERATOR);
        assertEquals("OBJ-1", asset.getPendingObjectId());
        assertEquals("KEY-1", asset.getPendingObjectKey());
        assertEquals(VehicleBodyUploadStatus.PENDING, asset.getUploadStatus());
        assertTrue(asset.getPendingExpiresAt() != null);
    }

    @Test
    @DisplayName("未核验对象不能写入 current；完成确认后 current 完整且清空 pending")
    void completeUploadRequiresUploaded() {
        VehicleBodyAsset asset = draft();
        asset.attachPendingUpload(ticket("OBJ-1", "KEY-1"), OPERATOR);
        assertThrows(VehicleBodyAssetStateInvalidException.class,
                () -> asset.completeUpload(imageObject("OBJ-1", "KEY-1", "PENDING"), OPERATOR));

        asset.completeUpload(imageObject("OBJ-1", "KEY-1", "UPLOADED"), OPERATOR);
        assertEquals("OBJ-1", asset.getCurrentObjectId());
        assertEquals("KEY-1", asset.getCurrentObjectKey());
        assertEquals("image/jpeg", asset.getCurrentContentType());
        assertEquals(VehicleBodyUploadStatus.UPLOADED, asset.getUploadStatus());
        assertNull(asset.getPendingObjectId());
        assertTrue(asset.isPreviewable());
        assertEquals(2, asset.getVersion());
    }

    @Test
    @DisplayName("未完成上传的资源不可激活")
    void activateRequiresCompleteCurrentObject() {
        VehicleBodyAsset asset = draft();
        assertThrows(VehicleBodyAssetStateInvalidException.class, () -> asset.activate(OPERATOR));

        asset.attachPendingUpload(ticket("OBJ-1", "KEY-1"), OPERATOR);
        asset.completeUpload(imageObject("OBJ-1", "KEY-1", "UPLOADED"), OPERATOR);
        asset.activate(OPERATOR);
        assertEquals(VehicleBodyAssetStatus.ACTIVE, asset.getStatus());
        assertTrue(asset.getEffectiveFrom() != null);
        assertEquals(3, asset.getVersion());
    }

    @Test
    @DisplayName("替换未完成时保留旧 current；完成后一次性切换并自增版本")
    void replacementKeepsOldCurrentUntilComplete() {
        VehicleBodyAsset asset = activeAssetWithCurrent();
        int versionBefore = asset.getVersion();

        asset.beginReplacement(null, "b.png", "image/png", 2048L, OPERATOR);
        assertEquals("OBJ-1", asset.getCurrentObjectId());
        assertEquals(VehicleBodyUploadStatus.PENDING, asset.getUploadStatus());
        assertNull(asset.getPendingObjectId());

        asset.attachPendingUpload(ticket("OBJ-2", "KEY-2"), OPERATOR);
        asset.completeReplacement(imageObject("OBJ-2", "KEY-2", "UPLOADED", "image/png", 2048L), OPERATOR);
        assertEquals("OBJ-2", asset.getCurrentObjectId());
        assertEquals("image/png", asset.getCurrentContentType());
        assertEquals(versionBefore + 1, asset.getVersion());
        assertNull(asset.getPendingObjectId());
    }

    @Test
    @DisplayName("替换失败（未核验）不否定旧 current")
    void failedReplacementKeepsOldCurrent() {
        VehicleBodyAsset asset = activeAssetWithCurrent();
        asset.beginReplacement(null, "b.png", "image/png", 2048L, OPERATOR);
        asset.attachPendingUpload(ticket("OBJ-2", "KEY-2"), OPERATOR);
        assertThrows(VehicleBodyAssetStateInvalidException.class,
                () -> asset.completeReplacement(imageObject("OBJ-2", "KEY-2", "PENDING"), OPERATOR));
        assertEquals("OBJ-1", asset.getCurrentObjectId());
        assertEquals("OBJ-2", asset.getPendingObjectId());

        asset.markUploadFailed(OPERATOR);
        assertEquals(VehicleBodyUploadStatus.FAILED, asset.getUploadStatus());
        assertEquals("OBJ-1", asset.getCurrentObjectId());
        assertTrue(asset.isPreviewable());
    }

    @Test
    @DisplayName("替换不得变更资源维度")
    void replacementCannotChangeDimensions() {
        VehicleBodyAsset asset = activeAssetWithCurrent();
        VehicleBodyDimensions other = VehicleBodyDimensions.of("MODEL_A", "VARIANT_A", "OC_EXT_BODY_COLOR_BLACK",
                VehicleBodyViewCode.MAIN, VehicleBodyState.LOCKED, VehicleBodyAssetRole.FULL_IMAGE, 0);
        assertThrows(VehicleBodyAssetStateInvalidException.class,
                () -> asset.beginReplacement(other, "b.png", "image/png", 2048L, OPERATOR));
    }

    @Test
    @DisplayName("元数据修改可变更维度并重算摘要")
    void modifyMetadataRecomputesDimensionHash() {
        VehicleBodyAsset asset = draft();
        String before = asset.getDimensionHash();
        VehicleBodyDimensions changed = VehicleBodyDimensions.of("MODEL_A", null, "OC_EXT_BODY_COLOR_BLACK",
                VehicleBodyViewCode.MAIN, VehicleBodyState.LOCKED, VehicleBodyAssetRole.FULL_IMAGE, 0);
        asset.modifyMetadata(changed, 800, 600, "改描述", OPERATOR);
        assertEquals("LOCKED", asset.getStateCode().name());
        assertEquals(800, asset.getWidth());
        assertEquals("改描述", asset.getDescription());
        assertEquals(changed.hash(), asset.getDimensionHash());
        assertFalse(before.equals(asset.getDimensionHash()));
    }

    @Test
    @DisplayName("仅 DRAFT 允许物理删除；ACTIVE 只能停用")
    void deleteOnlyDraftAndDeactivateOnlyActive() {
        VehicleBodyAsset draft = draft();
        draft.deleteDraft();

        VehicleBodyAsset active = activeAssetWithCurrent();
        assertThrows(VehicleBodyAssetStateInvalidException.class, active::deleteDraft);
        active.deactivate(OPERATOR);
        assertEquals(VehicleBodyAssetStatus.INACTIVE, active.getStatus());
        assertTrue(active.getEffectiveTo() != null);
        int versionAfterDeactivate = active.getVersion();
        // 重复停用幂等，不重复自增业务版本
        active.deactivate(OPERATOR);
        assertEquals(VehicleBodyAssetStatus.INACTIVE, active.getStatus());
        assertEquals(versionAfterDeactivate, active.getVersion());
    }

    @Test
    @DisplayName("DRAFT 资源不允许停用")
    void deactivateRejectsDraft() {
        VehicleBodyAsset draft = draft();
        assertThrows(VehicleBodyAssetStateInvalidException.class, () -> draft.deactivate(OPERATOR));
    }

    @Test
    @DisplayName("重复激活幂等且不重复自增版本")
    void activateIsIdempotent() {
        VehicleBodyAsset asset = activeAssetWithCurrent();
        int version = asset.getVersion();
        asset.activate(OPERATOR);
        assertEquals(version, asset.getVersion());
        assertEquals(VehicleBodyAssetStatus.ACTIVE, asset.getStatus());
    }

    @Test
    @DisplayName("创建草稿固化适用选装条件 JSON/摘要/数量，维度摘要包含条件")
    void createDraftStoresOverlayCondition() {
        VehicleBodyOverlayCondition condition = VehicleBodyOverlayCondition.of(List.of("OC_EXT_WHEEL_BLACK"), 5);
        VehicleBodyDimensions conditioned = VehicleBodyDimensions.of("MODEL_A", null, null,
                VehicleBodyViewCode.MAIN, VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.OVERLAY, 1, condition);
        VehicleBodyAsset asset = VehicleBodyAsset.createDraft(conditioned, "overlay.png", "image/png", 512L,
                null, null, null, OPERATOR);

        assertEquals(condition.getJson(), asset.getAppliesToOptionCodes());
        assertEquals(condition.getHash(), asset.getAppliesToHash());
        assertEquals(1, asset.getAppliesToCount());
        assertEquals(conditioned.hash(), asset.getDimensionHash());
        assertEquals(List.of("OC_EXT_WHEEL_BLACK"), asset.overlayCondition().getOptionCodes());
        assertEquals(List.of("OC_EXT_WHEEL_BLACK"), asset.dimensions().getAppliesToOptionCodes());
    }

    @Test
    @DisplayName("修改元数据可替换或清空适用条件并重算维度摘要")
    void modifyMetadataUpdatesOverlayCondition() {
        VehicleBodyOverlayCondition black = VehicleBodyOverlayCondition.of(List.of("OC_EXT_WHEEL_BLACK"), 5);
        VehicleBodyDimensions conditioned = VehicleBodyDimensions.of("MODEL_A", null, null,
                VehicleBodyViewCode.MAIN, VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.OVERLAY, 1, black);
        VehicleBodyAsset asset = VehicleBodyAsset.createDraft(conditioned, "overlay.png", "image/png", 512L,
                null, null, null, OPERATOR);
        String blackHash = asset.getDimensionHash();

        VehicleBodyDimensions silverDimensions = VehicleBodyDimensions.of("MODEL_A", null, null,
                VehicleBodyViewCode.MAIN, VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.OVERLAY, 1,
                VehicleBodyOverlayCondition.of(List.of("OC_EXT_WHEEL_SILVER"), 5));
        asset.modifyMetadata(silverDimensions, null, null, null, OPERATOR);
        assertEquals("OC_EXT_WHEEL_SILVER", asset.overlayCondition().getOptionCodes().get(0));
        assertFalse(blackHash.equals(asset.getDimensionHash()), "条件变化必须改变维度摘要");

        VehicleBodyDimensions cleared = VehicleBodyDimensions.of("MODEL_A", null, null,
                VehicleBodyViewCode.MAIN, VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.OVERLAY, 1);
        asset.modifyMetadata(cleared, null, null, null, OPERATOR);
        assertNull(asset.getAppliesToOptionCodes());
        assertNull(asset.getAppliesToHash());
        assertEquals(0, asset.getAppliesToCount());
        assertEquals(cleared.hash(), asset.getDimensionHash());
    }

    private VehicleBodyAsset draft() {
        return VehicleBodyAsset.createDraft(dimensions(), "car.jpg", "image/jpeg", 1024L, 800, 600, "默认图",
                OPERATOR);
    }

    private VehicleBodyAsset activeAssetWithCurrent() {
        VehicleBodyAsset asset = draft();
        asset.attachPendingUpload(ticket("OBJ-1", "KEY-1"), OPERATOR);
        asset.completeUpload(imageObject("OBJ-1", "KEY-1", "UPLOADED"), OPERATOR);
        asset.activate(OPERATOR);
        return asset;
    }

    private VehicleBodyDimensions dimensions() {
        return VehicleBodyDimensions.of("MODEL_A", "VARIANT_A", "OC_EXT_BODY_COLOR_BLACK", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0);
    }

    private VehicleBodyImageUploadTicket ticket(String objectId, String objectKey) {
        return VehicleBodyImageUploadTicket.builder()
                .objectId(objectId)
                .objectKey(objectKey)
                .uploadUrl("https://cos.example.com/presigned")
                .httpMethod("PUT")
                .contentType("image/jpeg")
                .expiresAt(System.currentTimeMillis() + 600000L)
                .build();
    }

    private VehicleBodyImageObject imageObject(String objectId, String objectKey, String status) {
        return imageObject(objectId, objectKey, status, "image/jpeg", 1024L);
    }

    private VehicleBodyImageObject imageObject(String objectId, String objectKey, String status, String contentType,
                                               Long sizeBytes) {
        return VehicleBodyImageObject.builder()
                .objectId(objectId)
                .objectKey(objectKey)
                .accessUrl("https://img.example.com/" + objectKey)
                .contentType(contentType)
                .sizeBytes(sizeBytes)
                .etag("etag-" + objectId)
                .status(status)
                .build();
    }

}
