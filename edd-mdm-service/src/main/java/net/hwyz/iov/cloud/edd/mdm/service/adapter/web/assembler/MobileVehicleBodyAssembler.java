package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.assembler;

import net.hwyz.iov.cloud.edd.mdm.api.vo.response.MobileVehicleBodyResolveResponse;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyRenderDto;

import java.util.List;

/**
 * 车体图移动端渲染结果到对外响应视图的装配器（MDM-DSN-CR-044 §2.1）
 * <p>
 * 只映射渲染所需字段；sourceObjectKey、ossObjectId、createBy、failureReason、包内路径等内部字段不进入响应。
 *
 * @author hwyz_leo
 */
public final class MobileVehicleBodyAssembler {

    private MobileVehicleBodyAssembler() {
    }

    /**
     * 渲染结果转移动端响应。
     *
     * @param dto 渲染结果
     * @return 移动端响应
     */
    public static MobileVehicleBodyResolveResponse toResponse(MobileVehicleBodyRenderDto dto) {
        if (dto == null) {
            return null;
        }
        List<MobileVehicleBodyResolveResponse.AssetView> assets = dto.getAssets() == null
                ? List.of()
                : dto.getAssets().stream().map(MobileVehicleBodyAssembler::toAssetView).toList();
        return MobileVehicleBodyResolveResponse.builder()
                .packageInfo(MobileVehicleBodyResolveResponse.PackageView.builder()
                        .packageId(dto.getPackageId())
                        .packageVersion(dto.getPackageVersion())
                        .sha256(dto.getSha256())
                        .manifestSha256(dto.getManifestSha256())
                        .downloadUrl(dto.getDownloadUrl())
                        .downloadExpiresAt(dto.getDownloadExpiresAt())
                        .build())
                .manifest(MobileVehicleBodyResolveResponse.ManifestView.builder()
                        .schemaVersion(dto.getManifestSchemaVersion())
                        .assets(assets)
                        .build())
                .build();
    }

    private static MobileVehicleBodyResolveResponse.AssetView toAssetView(MobileVehicleBodyAssetDto asset) {
        if (asset == null) {
            return null;
        }
        return MobileVehicleBodyResolveResponse.AssetView.builder()
                .assetId(asset.getAssetId())
                .assetVersion(asset.getAssetVersion())
                .variantCode(asset.getVariantCode())
                .viewCode(asset.getViewCode())
                .stateCode(asset.getStateCode())
                .assetRole(asset.getAssetRole())
                .sortOrder(asset.getSortOrder())
                .appliesTo(asset.getAppliesTo() == null ? List.of() : asset.getAppliesTo())
                .width(asset.getWidth())
                .height(asset.getHeight())
                .sizeBytes(asset.getSizeBytes())
                .sha256(asset.getSha256())
                .imageUrl(asset.getImageUrl())
                .build();
    }

}
