package net.hwyz.iov.cloud.edd.mdm.service.application.assembler;

import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyRenderDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetHistoryDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyAssetPreviewDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageItemDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageResolveResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyAssetHistory;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;

import java.util.List;
/**
 * 车型车体图领域对象到应用 DTO 的装配器（Product 子域，MDM-DSN-CR-042）
 *
 * @author hwyz_leo
 */
public final class VehicleBodyDomainAssembler {

    private VehicleBodyDomainAssembler() {
    }

    /**
     * 资源聚合转 DTO。
     *
     * @param asset 资源聚合
     * @return 资源 DTO
     */
    public static VehicleBodyAssetDto toDto(VehicleBodyAsset asset) {
        if (asset == null) {
            return null;
        }
        return VehicleBodyAssetDto.builder()
                .id(asset.getId())
                .dimensionHash(asset.getDimensionHash())
                .modelCode(asset.getModelCode())
                .variantCode(asset.getVariantCode())
                .bodyColorOptionCode(asset.getBodyColorOptionCode())
                .viewCode(nameOf(asset.getViewCode()))
                .stateCode(nameOf(asset.getStateCode()))
                .assetRole(nameOf(asset.getAssetRole()))
                .sortOrder(asset.getSortOrder())
                .appliesToOptionCodes(appliesToOf(asset.getAppliesToOptionCodes()))
                .appliesToCount(asset.getAppliesToCount() == null ? 0 : asset.getAppliesToCount())
                .uploadStatus(nameOf(asset.getUploadStatus()))
                .status(nameOf(asset.getStatus()))
                .version(asset.getVersion())
                .currentObjectId(asset.getCurrentObjectId())
                .currentObjectKey(asset.getCurrentObjectKey())
                .currentAccessUrl(asset.getCurrentAccessUrl())
                .currentContentType(asset.getCurrentContentType())
                .currentSizeBytes(asset.getCurrentSizeBytes())
                .currentEtag(asset.getCurrentEtag())
                .pendingObjectId(asset.getPendingObjectId())
                .pendingOriginalFilename(asset.getPendingOriginalFilename())
                .pendingDeclaredSizeBytes(asset.getPendingDeclaredSizeBytes())
                .pendingExpiresAt(asset.getPendingExpiresAt())
                .width(asset.getWidth())
                .height(asset.getHeight())
                .description(asset.getDescription())
                .effectiveFrom(asset.getEffectiveFrom())
                .effectiveTo(asset.getEffectiveTo())
                .createBy(asset.getCreateBy())
                .createTime(asset.getCreateTime())
                .modifyBy(asset.getModifyBy())
                .modifyTime(asset.getModifyTime())
                .build();
    }

    /**
     * 历史快照转 DTO。
     *
     * @param history 历史快照
     * @return 历史 DTO
     */
    public static VehicleBodyAssetHistoryDto toHistoryDto(VehicleBodyAssetHistory history) {
        if (history == null) {
            return null;
        }
        return VehicleBodyAssetHistoryDto.builder()
                .snapshotId(history.getSnapshotId())
                .entityId(history.getEntityId())
                .operationType(nameOf(history.getOperationType()))
                .snapshotTime(history.getSnapshotTime())
                .operator(history.getOperator())
                .version(history.getVersion())
                .status(nameOf(history.getStatus()))
                .uploadStatus(nameOf(history.getUploadStatus()))
                .modelCode(history.getModelCode())
                .variantCode(history.getVariantCode())
                .bodyColorOptionCode(history.getBodyColorOptionCode())
                .viewCode(nameOf(history.getViewCode()))
                .stateCode(nameOf(history.getStateCode()))
                .assetRole(nameOf(history.getAssetRole()))
                .sortOrder(history.getSortOrder())
                .appliesToOptionCodes(appliesToOf(history.getAppliesToOptionCodes()))
                .currentObjectId(history.getCurrentObjectId())
                .currentObjectKey(history.getCurrentObjectKey())
                .currentContentType(history.getCurrentContentType())
                .currentSizeBytes(history.getCurrentSizeBytes())
                .currentEtag(history.getCurrentEtag())
                .pendingObjectId(history.getPendingObjectId())
                .description(history.getDescription())
                .build();
    }

    /**
     * 资源聚合转预览 DTO；无已确认对象时 previewable=false。
     *
     * @param asset 资源聚合
     * @return 预览 DTO
     */
    public static VehicleBodyAssetPreviewDto toPreviewDto(VehicleBodyAsset asset) {
        return VehicleBodyAssetPreviewDto.builder()
                .id(asset.getId())
                .previewable(asset.isPreviewable())
                .currentObjectId(asset.getCurrentObjectId())
                .accessUrl(asset.isPreviewable() ? asset.getCurrentAccessUrl() : null)
                .contentType(asset.getCurrentContentType())
                .sizeBytes(asset.getCurrentSizeBytes())
                .etag(asset.getCurrentEtag())
                .width(asset.getWidth())
                .height(asset.getHeight())
                .status(nameOf(asset.getStatus()))
                .build();
    }

    /**
     * 资源包聚合转 DTO。
     *
     * @param vehicleBodyPackage 资源包聚合
     * @return 资源包 DTO
     */
    public static VehicleBodyPackageDto toDto(VehicleBodyPackage vehicleBodyPackage) {
        if (vehicleBodyPackage == null) {
            return null;
        }
        List<VehicleBodyPackageItemDto> itemDtos = vehicleBodyPackage.getItems() == null
                ? List.of()
                : vehicleBodyPackage.getItems().stream().map(VehicleBodyDomainAssembler::toItemDto).toList();
        return VehicleBodyPackageDto.builder()
                .packageId(vehicleBodyPackage.getPackageId())
                .modelCode(vehicleBodyPackage.getModelCode())
                .bodyColorOptionCode(vehicleBodyPackage.getBodyColorOptionCode())
                .packageVersion(vehicleBodyPackage.getPackageVersion())
                .status(nameOf(vehicleBodyPackage.getStatus()))
                .failureReason(vehicleBodyPackage.getFailureReason())
                .snapshotHash(vehicleBodyPackage.getSnapshotHash())
                .ossObjectId(vehicleBodyPackage.getOssObjectId())
                .ossObjectKey(vehicleBodyPackage.getOssObjectKey())
                .sizeBytes(vehicleBodyPackage.getSizeBytes())
                .sha256(vehicleBodyPackage.getSha256())
                .manifestSha256(vehicleBodyPackage.getManifestSha256())
                .publishedAt(vehicleBodyPackage.getPublishedAt())
                .createBy(vehicleBodyPackage.getCreateBy())
                .createTime(vehicleBodyPackage.getCreateTime())
                .items(itemDtos)
                .build();
    }

    /**
     * 快照项转 DTO。
     *
     * @param item 快照项
     * @return 快照项 DTO
     */
    public static VehicleBodyPackageItemDto toItemDto(VehicleBodyPackageItem item) {
        return VehicleBodyPackageItemDto.builder()
                .id(item.getId())
                .assetId(item.getAssetId())
                .assetVersion(item.getAssetVersion())
                .variantCode(item.getVariantCode())
                .bodyColorOptionCode(item.getBodyColorOptionCode())
                .viewCode(nameOf(item.getViewCode()))
                .stateCode(nameOf(item.getStateCode()))
                .assetRole(nameOf(item.getAssetRole()))
                .sortOrder(item.getSortOrder())
                .appliesToOptionCodes(appliesToOf(item.getAppliesToOptionCodes()))
                .sourceObjectId(item.getSourceObjectId())
                .sourceObjectKey(item.getSourceObjectKey())
                .packagePath(item.getPackagePath())
                .contentType(item.getContentType())
                .sizeBytes(item.getSizeBytes())
                .width(item.getWidth())
                .height(item.getHeight())
                .fileSha256(item.getFileSha256())
                .build();
    }

    /**
     * 资源包聚合与短期下载地址组装查询结果。
     *
     * @param vehicleBodyPackage 资源包聚合
     * @param resolvedVariantCode 解析得到的版本 code
     * @param downloadUrl         短期下载地址
     * @param expiresAt           下载地址过期时间
     * @return 查询结果 DTO
     */
    public static VehicleBodyPackageResolveResultDto toResolveResult(VehicleBodyPackage vehicleBodyPackage,
                                                                     String resolvedVariantCode,
                                                                     String downloadUrl, Long expiresAt) {
        return VehicleBodyPackageResolveResultDto.builder()
                .packageId(vehicleBodyPackage.getPackageId())
                .packageVersion(vehicleBodyPackage.getPackageVersion())
                .modelCode(vehicleBodyPackage.getModelCode())
                .bodyColorOptionCode(vehicleBodyPackage.getBodyColorOptionCode())
                .resolvedVariantCode(resolvedVariantCode)
                .status(nameOf(vehicleBodyPackage.getStatus()))
                .sizeBytes(vehicleBodyPackage.getSizeBytes())
                .sha256(vehicleBodyPackage.getSha256())
                .manifestSha256(vehicleBodyPackage.getManifestSha256())
                .publishedAt(vehicleBodyPackage.getPublishedAt())
                .downloadUrl(downloadUrl)
                .downloadExpiresAt(expiresAt)
                .build();
    }

    /**
     * 资源包聚合与整包下载地址组装移动端渲染结果（MDM-DSN-CR-044 §2.1）。
     * <p>
     * 逐图渲染项全部取自发布事务冻结的快照项：imageUrl 使用快照冻结的图片公有读地址，
     * sha256 使用打包时实际计算的逐文件摘要，保证与离线包内图片一致。
     *
     * @param vehicleBodyPackage   READY 资源包聚合（含快照项）
     * @param downloadUrl          整包短期下载地址
     * @param downloadExpiresAt    下载地址过期时间
     * @param manifestSchemaVersion manifest schema 版本
     * @return 移动端渲染结果
     */
    public static MobileVehicleBodyRenderDto toMobileRender(VehicleBodyPackage vehicleBodyPackage,
                                                            String downloadUrl, Long downloadExpiresAt,
                                                            Integer manifestSchemaVersion) {
        if (vehicleBodyPackage == null) {
            return null;
        }
        List<MobileVehicleBodyAssetDto> assets = vehicleBodyPackage.getItems() == null
                ? List.of()
                : vehicleBodyPackage.getItems().stream()
                .map(VehicleBodyDomainAssembler::toMobileAssetDto)
                .toList();
        return MobileVehicleBodyRenderDto.builder()
                .packageId(vehicleBodyPackage.getPackageId())
                .packageVersion(vehicleBodyPackage.getPackageVersion())
                .sha256(vehicleBodyPackage.getSha256())
                .manifestSha256(vehicleBodyPackage.getManifestSha256())
                .downloadUrl(downloadUrl)
                .downloadExpiresAt(downloadExpiresAt)
                .manifestSchemaVersion(manifestSchemaVersion)
                .assets(assets)
                .build();
    }

    /**
     * 快照项转移动端逐图渲染项；仅保留渲染字段，不下发包内路径与源对象内部标识。
     *
     * @param item 快照项
     * @return 逐图渲染项
     */
    public static MobileVehicleBodyAssetDto toMobileAssetDto(VehicleBodyPackageItem item) {
        if (item == null) {
            return null;
        }
        return MobileVehicleBodyAssetDto.builder()
                .assetId(item.getAssetId())
                .assetVersion(item.getAssetVersion())
                .variantCode(item.getVariantCode())
                .viewCode(nameOf(item.getViewCode()))
                .stateCode(nameOf(item.getStateCode()))
                .assetRole(nameOf(item.getAssetRole()))
                .sortOrder(item.getSortOrder())
                .appliesTo(appliesToOf(item.getAppliesToOptionCodes()))
                .width(item.getWidth())
                .height(item.getHeight())
                .sizeBytes(item.getSizeBytes())
                .sha256(item.getFileSha256())
                .imageUrl(item.getSourceAccessUrl())
                .build();
    }

    private static String nameOf(Enum<?> value) {
        return value == null ? null : value.name();
    }

    /**
     * 库内规范化条件 JSON 转条件码列表，无条件返回空列表。
     *
     * @param json 规范化 JSON 数组串
     * @return 条件码列表
     */
    private static List<String> appliesToOf(String json) {
        VehicleBodyOverlayCondition condition = VehicleBodyOverlayCondition.restore(json);
        return condition == null ? List.of() : condition.getOptionCodes();
    }

}
