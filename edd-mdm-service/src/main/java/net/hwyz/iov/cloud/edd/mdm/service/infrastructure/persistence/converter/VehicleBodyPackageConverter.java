package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.converter;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyPackageItemPo;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po.VehicleBodyPackagePo;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

/**
 * 车型车体图资源包与快照项转换器
 *
 * @author hwyz_leo
 */
@Component
public class VehicleBodyPackageConverter {

    /**
     * 持久化对象转领域聚合。
     *
     * @param po 持久化对象
     * @return 领域聚合
     */
    public VehicleBodyPackage toDomain(VehicleBodyPackagePo po) {
        if (po == null) {
            return null;
        }
        return VehicleBodyPackage.builder()
                .id(po.getId())
                .packageId(po.getPackageId())
                .scopeHash(po.getScopeHash())
                .activeScopeHash(po.getActiveScopeHash())
                .requestId(po.getRequestId())
                .modelCode(po.getModelCode())
                .bodyColorOptionCode(po.getBodyColorOptionCode())
                .packageVersion(po.getPackageVersion())
                .snapshotHash(po.getSnapshotHash())
                .status(enumOf(VehicleBodyPackageStatus.class, po.getStatus()))
                .failureReason(po.getFailureReason())
                .ossObjectId(po.getOssObjectId())
                .ossObjectKey(po.getOssObjectKey())
                .sizeBytes(po.getSizeBytes())
                .sha256(po.getSha256())
                .manifestSha256(po.getManifestSha256())
                .publishedAt(po.getPublishedAt())
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .rowVersion(po.getRowVersion())
                .rowValid(po.getRowValid())
                .items(new ArrayList<>())
                .build();
    }

    /**
     * 领域聚合转持久化对象。
     *
     * @param domain 领域聚合
     * @return 持久化对象
     */
    public VehicleBodyPackagePo toPo(VehicleBodyPackage domain) {
        if (domain == null) {
            return null;
        }
        return VehicleBodyPackagePo.builder()
                .id(domain.getId())
                .packageId(domain.getPackageId())
                .scopeHash(domain.getScopeHash())
                .activeScopeHash(domain.getActiveScopeHash())
                .requestId(domain.getRequestId())
                .modelCode(domain.getModelCode())
                .bodyColorOptionCode(domain.getBodyColorOptionCode())
                .packageVersion(domain.getPackageVersion())
                .snapshotHash(domain.getSnapshotHash())
                .status(nameOf(domain.getStatus()))
                .failureReason(domain.getFailureReason())
                .ossObjectId(domain.getOssObjectId())
                .ossObjectKey(domain.getOssObjectKey())
                .sizeBytes(domain.getSizeBytes())
                .sha256(domain.getSha256())
                .manifestSha256(domain.getManifestSha256())
                .publishedAt(domain.getPublishedAt())
                .createBy(domain.getCreateBy())
                .createTime(domain.getCreateTime())
                .modifyBy(domain.getModifyBy())
                .modifyTime(domain.getModifyTime())
                .rowVersion(domain.getRowVersion())
                .rowValid(domain.getRowValid())
                .build();
    }

    /**
     * 快照项领域实体转持久化对象。
     *
     * @param item 快照项
     * @return 持久化对象
     */
    public VehicleBodyPackageItemPo toItemPo(VehicleBodyPackageItem item) {
        if (item == null) {
            return null;
        }
        return VehicleBodyPackageItemPo.builder()
                .id(item.getId())
                .packageId(item.getPackageId())
                .assetId(item.getAssetId())
                .assetVersion(item.getAssetVersion())
                .modelCode(item.getModelCode())
                .variantCode(item.getVariantCode())
                .bodyColorOptionCode(item.getBodyColorOptionCode())
                .viewCode(nameOf(item.getViewCode()))
                .stateCode(nameOf(item.getStateCode()))
                .assetRole(nameOf(item.getAssetRole()))
                .sortOrder(item.getSortOrder())
                .appliesToOptionCodes(item.getAppliesToOptionCodes())
                .appliesToHash(item.getAppliesToHash())
                .sourceObjectId(item.getSourceObjectId())
                .sourceObjectKey(item.getSourceObjectKey())
                .sourceAccessUrl(item.getSourceAccessUrl())
                .packagePath(item.getPackagePath())
                .contentType(item.getContentType())
                .sizeBytes(item.getSizeBytes())
                .width(item.getWidth())
                .height(item.getHeight())
                .fileSha256(item.getFileSha256())
                .createBy(item.getCreateBy())
                .createTime(item.getCreateTime())
                .modifyBy(item.getModifyBy())
                .modifyTime(item.getModifyTime())
                .rowVersion(item.getRowVersion())
                .rowValid(item.getRowValid())
                .build();
    }

    /**
     * 快照项持久化对象转领域实体。
     *
     * @param po 持久化对象
     * @return 快照项
     */
    public VehicleBodyPackageItem toItemDomain(VehicleBodyPackageItemPo po) {
        if (po == null) {
            return null;
        }
        return VehicleBodyPackageItem.builder()
                .id(po.getId())
                .packageId(po.getPackageId())
                .assetId(po.getAssetId())
                .assetVersion(po.getAssetVersion())
                .modelCode(po.getModelCode())
                .variantCode(po.getVariantCode())
                .bodyColorOptionCode(po.getBodyColorOptionCode())
                .viewCode(enumOf(VehicleBodyViewCode.class, po.getViewCode()))
                .stateCode(enumOf(VehicleBodyState.class, po.getStateCode()))
                .assetRole(enumOf(VehicleBodyAssetRole.class, po.getAssetRole()))
                .sortOrder(po.getSortOrder())
                .appliesToOptionCodes(po.getAppliesToOptionCodes())
                .appliesToHash(po.getAppliesToHash())
                .sourceObjectId(po.getSourceObjectId())
                .sourceObjectKey(po.getSourceObjectKey())
                .sourceAccessUrl(po.getSourceAccessUrl())
                .packagePath(po.getPackagePath())
                .contentType(po.getContentType())
                .sizeBytes(po.getSizeBytes())
                .width(po.getWidth())
                .height(po.getHeight())
                .fileSha256(po.getFileSha256())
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
