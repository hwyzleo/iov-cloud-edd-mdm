package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.controller.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.api.service.VehicleBodyPackageService;
import net.hwyz.iov.cloud.edd.mdm.api.vo.request.VehicleBodyPackageResolveRequest;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.VehicleBodyPackageResolveResponse;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageResolveResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.service.VehicleBodyPackageAppService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 车型车体图资源包 Service 查询端（MDM-DSN-CR-042 §6.2 / F33）
 * <p>
 * 无 READY 返回 812155，颜色未解析返回 812151，OSS 故障返回 812154；
 * 下载地址为短期凭证，不落库、不写日志。
 *
 * @author hwyz_leo
 */
@RestController
@RequestMapping("/api/service/vehicleBody/v1")
@RequiredArgsConstructor
public class ServiceVehicleBodyPackageController implements VehicleBodyPackageService {

    private final VehicleBodyPackageAppService vehicleBodyPackageAppService;

    @Override
    @PostMapping("/packages/resolve")
    public VehicleBodyPackageResolveResponse resolve(@RequestBody VehicleBodyPackageResolveRequest request) {
        VehicleBodyPackageResolveResultDto result = vehicleBodyPackageAppService.resolve(
                request.getConfigurationCode(), request.getModelCode(), request.getVariantCode(),
                request.getBodyColorOptionCode(), request.getOptionCodes());
        return toResponse(result);
    }

    @Override
    @GetMapping("/packages/{packageId}")
    public VehicleBodyPackageResolveResponse getPackage(@PathVariable("packageId") String packageId) {
        return toResponse(vehicleBodyPackageAppService.getReadyPackage(packageId));
    }

    private VehicleBodyPackageResolveResponse toResponse(VehicleBodyPackageResolveResultDto dto) {
        return VehicleBodyPackageResolveResponse.builder()
                .packageId(dto.getPackageId())
                .packageVersion(dto.getPackageVersion())
                .modelCode(dto.getModelCode())
                .bodyColorOptionCode(dto.getBodyColorOptionCode())
                .resolvedVariantCode(dto.getResolvedVariantCode())
                .status(dto.getStatus())
                .sizeBytes(dto.getSizeBytes())
                .sha256(dto.getSha256())
                .manifestSha256(dto.getManifestSha256())
                .publishedAt(dto.getPublishedAt())
                .downloadUrl(dto.getDownloadUrl())
                .downloadExpiresAt(dto.getDownloadExpiresAt())
                .build();
    }

}
