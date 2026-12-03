package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.converter;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyAssetHistory;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOperationType;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyUploadStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyAssetHistoryPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyAssetPo;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * 车型车体图资源与历史快照转换器
 *
 * @author hwyz_leo
 */
@Component
public class VehicleBodyAssetConverter {

    /**
     * 持久化对象转领域聚合。
     *
     * @param po 持久化对象
     * @return 领域聚合
     */
    public VehicleBodyAsset toDomain(VehicleBodyAssetPo po) {
        if (po == null) {
            return null;
        }
        return VehicleBodyAsset.builder()
                .id(po.getId())
                .dimensionHash(po.getDimensionHash())
                .modelCode(po.getModelCode())
                .variantCode(po.getVariantCode())
                .bodyColorOptionCode(po.getBodyColorOptionCode())
                .viewCode(enumOf(VehicleBodyViewCode.class, po.getViewCode()))
                .stateCode(enumOf(VehicleBodyState.class, po.getStateCode()))
                .assetRole(enumOf(VehicleBodyAssetRole.class, po.getAssetRole()))
                .sortOrder(po.getSortOrder())
                .appliesToOptionCodes(po.getAppliesToOptionCodes())
                .appliesToHash(po.getAppliesToHash())
                .appliesToCount(po.getAppliesToCount())
                .currentObjectId(po.getCurrentObjectId())
                .currentObjectKey(po.getCurrentObjectKey())
                .currentAccessUrl(po.getCurrentAccessUrl())
                .currentContentType(po.getCurrentContentType())
                .currentSizeBytes(po.getCurrentSizeBytes())
                .currentEtag(po.getCurrentEtag())
                .pendingObjectId(po.getPendingObjectId())
                .pendingObjectKey(po.getPendingObjectKey())
                .pendingOriginalFilename(po.getPendingOriginalFilename())
                .pendingContentType(po.getPendingContentType())
                .pendingDeclaredSizeBytes(po.getPendingDeclaredSizeBytes())
                .pendingExpiresAt(po.getPendingExpiresAt())
                .uploadStatus(enumOf(VehicleBodyUploadStatus.class, po.getUploadStatus()))
                .width(po.getWidth())
                .height(po.getHeight())
                .description(po.getDescription())
                .sourceSystem(po.getSourceSystem())
                .sourceId(po.getSourceId())
                .sourceVersion(po.getSourceVersion())
                .ingestionChannel(po.getIngestionChannel())
                .ingestionTime(po.getIngestionTime())
                .sourcePayloadHash(po.getSourcePayloadHash())
                .version(po.getVersion())
                .effectiveFrom(po.getEffectiveFrom())
                .effectiveTo(po.getEffectiveTo())
                .status(enumOf(VehicleBodyAssetStatus.class, po.getStatus()))
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .rowVersion(po.getRowVersion())
                .rowValid(po.getRowValid())
                .build();
    }

    /**
     * 领域聚合转持久化对象。
     *
     * @param domain 领域聚合
     * @return 持久化对象
     */
    public VehicleBodyAssetPo toPo(VehicleBodyAsset domain) {
        if (domain == null) {
            return null;
        }
        return VehicleBodyAssetPo.builder()
                .id(domain.getId())
                .dimensionHash(domain.getDimensionHash())
                .modelCode(domain.getModelCode())
                .variantCode(domain.getVariantCode())
                .bodyColorOptionCode(domain.getBodyColorOptionCode())
                .viewCode(nameOf(domain.getViewCode()))
                .stateCode(nameOf(domain.getStateCode()))
                .assetRole(nameOf(domain.getAssetRole()))
                .sortOrder(domain.getSortOrder())
                .appliesToOptionCodes(domain.getAppliesToOptionCodes())
                .appliesToHash(domain.getAppliesToHash())
                .appliesToCount(domain.getAppliesToCount())
                .currentObjectId(domain.getCurrentObjectId())
                .currentObjectKey(domain.getCurrentObjectKey())
                .currentAccessUrl(domain.getCurrentAccessUrl())
                .currentContentType(domain.getCurrentContentType())
                .currentSizeBytes(domain.getCurrentSizeBytes())
                .currentEtag(domain.getCurrentEtag())
                .pendingObjectId(domain.getPendingObjectId())
                .pendingObjectKey(domain.getPendingObjectKey())
                .pendingOriginalFilename(domain.getPendingOriginalFilename())
                .pendingContentType(domain.getPendingContentType())
                .pendingDeclaredSizeBytes(domain.getPendingDeclaredSizeBytes())
                .pendingExpiresAt(domain.getPendingExpiresAt())
                .uploadStatus(nameOf(domain.getUploadStatus()))
                .width(domain.getWidth())
                .height(domain.getHeight())
                .description(domain.getDescription())
                .sourceSystem(domain.getSourceSystem())
                .sourceId(domain.getSourceId())
                .sourceVersion(domain.getSourceVersion())
                .ingestionChannel(domain.getIngestionChannel())
                .ingestionTime(domain.getIngestionTime())
                .sourcePayloadHash(domain.getSourcePayloadHash())
                .version(domain.getVersion())
                .effectiveFrom(domain.getEffectiveFrom())
                .effectiveTo(domain.getEffectiveTo())
                .status(nameOf(domain.getStatus()))
                .createBy(domain.getCreateBy())
                .createTime(domain.getCreateTime())
                .modifyBy(domain.getModifyBy())
                .modifyTime(domain.getModifyTime())
                .rowVersion(domain.getRowVersion())
                .rowValid(domain.getRowValid())
                .build();
    }

    /**
     * 由主表现状构造历史快照持久化对象。
     *
     * @param domain        领域聚合
     * @param operationType 操作类型
     * @param operator      操作人
     * @return 历史快照持久化对象
     */
    public VehicleBodyAssetHistoryPo toHistoryPo(VehicleBodyAsset domain, VehicleBodyOperationType operationType,
                                                 String operator) {
        VehicleBodyAssetPo po = toPo(domain);
        if (po == null) {
            return null;
        }
        return VehicleBodyAssetHistoryPo.builder()
                .entityId(po.getId())
                .operationType(operationType == null ? null : operationType.name())
                .snapshotTime(new Date())
                .operator(operator)
                .dimensionHash(po.getDimensionHash())
                .modelCode(po.getModelCode())
                .variantCode(po.getVariantCode())
                .bodyColorOptionCode(po.getBodyColorOptionCode())
                .viewCode(po.getViewCode())
                .stateCode(po.getStateCode())
                .assetRole(po.getAssetRole())
                .sortOrder(po.getSortOrder())
                .appliesToOptionCodes(po.getAppliesToOptionCodes())
                .appliesToHash(po.getAppliesToHash())
                .appliesToCount(po.getAppliesToCount())
                .currentObjectId(po.getCurrentObjectId())
                .currentObjectKey(po.getCurrentObjectKey())
                .currentAccessUrl(po.getCurrentAccessUrl())
                .currentContentType(po.getCurrentContentType())
                .currentSizeBytes(po.getCurrentSizeBytes())
                .currentEtag(po.getCurrentEtag())
                .pendingObjectId(po.getPendingObjectId())
                .pendingObjectKey(po.getPendingObjectKey())
                .pendingOriginalFilename(po.getPendingOriginalFilename())
                .pendingContentType(po.getPendingContentType())
                .pendingDeclaredSizeBytes(po.getPendingDeclaredSizeBytes())
                .pendingExpiresAt(po.getPendingExpiresAt())
                .uploadStatus(po.getUploadStatus())
                .width(po.getWidth())
                .height(po.getHeight())
                .description(po.getDescription())
                .sourceSystem(po.getSourceSystem())
                .sourceId(po.getSourceId())
                .sourceVersion(po.getSourceVersion())
                .ingestionChannel(po.getIngestionChannel())
                .ingestionTime(po.getIngestionTime())
                .sourcePayloadHash(po.getSourcePayloadHash())
                .version(po.getVersion())
                .effectiveFrom(po.getEffectiveFrom())
                .effectiveTo(po.getEffectiveTo())
                .status(po.getStatus())
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .rowVersion(po.getRowVersion())
                .rowValid(po.getRowValid())
                .build();
    }

    /**
     * 历史快照持久化对象转领域实体。
     *
     * @param po 历史快照持久化对象
     * @return 历史实体
     */
    public VehicleBodyAssetHistory toHistoryDomain(VehicleBodyAssetHistoryPo po) {
        if (po == null) {
            return null;
        }
        return VehicleBodyAssetHistory.builder()
                .snapshotId(po.getSnapshotId())
                .entityId(po.getEntityId())
                .operationType(enumOf(VehicleBodyOperationType.class, po.getOperationType()))
                .snapshotTime(po.getSnapshotTime())
                .operator(po.getOperator())
                .id(po.getEntityId())
                .dimensionHash(po.getDimensionHash())
                .modelCode(po.getModelCode())
                .variantCode(po.getVariantCode())
                .bodyColorOptionCode(po.getBodyColorOptionCode())
                .viewCode(enumOf(VehicleBodyViewCode.class, po.getViewCode()))
                .stateCode(enumOf(VehicleBodyState.class, po.getStateCode()))
                .assetRole(enumOf(VehicleBodyAssetRole.class, po.getAssetRole()))
                .sortOrder(po.getSortOrder())
                .appliesToOptionCodes(po.getAppliesToOptionCodes())
                .appliesToHash(po.getAppliesToHash())
                .appliesToCount(po.getAppliesToCount())
                .currentObjectId(po.getCurrentObjectId())
                .currentObjectKey(po.getCurrentObjectKey())
                .currentAccessUrl(po.getCurrentAccessUrl())
                .currentContentType(po.getCurrentContentType())
                .currentSizeBytes(po.getCurrentSizeBytes())
                .currentEtag(po.getCurrentEtag())
                .pendingObjectId(po.getPendingObjectId())
                .pendingObjectKey(po.getPendingObjectKey())
                .pendingOriginalFilename(po.getPendingOriginalFilename())
                .pendingContentType(po.getPendingContentType())
                .pendingDeclaredSizeBytes(po.getPendingDeclaredSizeBytes())
                .pendingExpiresAt(po.getPendingExpiresAt())
                .uploadStatus(enumOf(VehicleBodyUploadStatus.class, po.getUploadStatus()))
                .width(po.getWidth())
                .height(po.getHeight())
                .description(po.getDescription())
                .sourceSystem(po.getSourceSystem())
                .sourceId(po.getSourceId())
                .sourceVersion(po.getSourceVersion())
                .ingestionChannel(po.getIngestionChannel())
                .ingestionTime(po.getIngestionTime())
                .sourcePayloadHash(po.getSourcePayloadHash())
                .version(po.getVersion())
                .effectiveFrom(po.getEffectiveFrom())
                .effectiveTo(po.getEffectiveTo())
                .status(enumOf(VehicleBodyAssetStatus.class, po.getStatus()))
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .rowVersion(po.getRowVersion())
                .rowValid(po.getRowValid())
                .build();
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, String value) {
        return value == null || value.isBlank() ? null : Enum.valueOf(type, value);
    }

    private static String nameOf(Enum<?> value) {
        return value == null ? null : value.name();
    }

}
