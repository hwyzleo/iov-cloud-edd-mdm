package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.assembler.VehicleBodyDomainAssembler;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyRenderDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorUnresolvedException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOssUnavailableException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackageNotReadyException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageDownloadUrl;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyResolvedReference;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.VehicleBodyReferenceResolver;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.zip.VehicleBodyPackageZipBuilder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 车体图移动端只读查询应用服务（Product 子域，MDM-DSN-CR-044 US-142 / §3）
 * <p>
 * 薄编排层，无新增领域规则：复用 {@link VehicleBodyReferenceResolver}（含 812151 颜色唯一性校验）、
 * {@link VehicleBodyPackageRepository#findLatestReady}（无 READY → 812155）与
 * {@link VehicleBodyPackageStorageGateway#createDownloadUrl}（失败 fail-closed → 812154）。
 * 只读：不改包、不改资源、不写历史、不写 Outbox；不接收 VIN，不做图片合成与条件裁剪。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MobileVehicleBodyQueryAppService {

    private final VehicleBodyReferenceResolver vehicleBodyReferenceResolver;
    private final VehicleBodyPackageRepository vehicleBodyPackageRepository;
    private final VehicleBodyPackageStorageGateway vehicleBodyPackageStorageGateway;

    /**
     * 按 Configuration 或显式维度解析当前 READY 包，返回渲染清单与整包离线下载信息。
     *
     * @param configurationCode   配置 code（与显式维度二选一）
     * @param modelCode           车型 code（显式路径）
     * @param variantCode         版本 code（显式路径，可选）
     * @param bodyColorOptionCode 车身颜色 Option Code（显式路径）
     * @param optionCodes         车辆完整选装 Option Code 集合（可选，不参与包定位）
     * @return 移动端渲染结果
     */
    public MobileVehicleBodyRenderDto resolve(String configurationCode, String modelCode, String variantCode,
                                              String bodyColorOptionCode, List<String> optionCodes) {
        if (optionCodes != null && !optionCodes.isEmpty()) {
            log.debug("移动端车体图查询收到车辆选装集合（不参与包定位，由客户端读 manifest appliesTo 筛选）: {}",
                    optionCodes);
        }
        VehicleBodyResolvedReference reference = resolveReference(configurationCode, modelCode, variantCode,
                bodyColorOptionCode);
        VehicleBodyPackage vehicleBodyPackage = vehicleBodyPackageRepository
                .findLatestReady(reference.scopeHash())
                .orElseThrow(() -> new VehicleBodyPackageNotReadyException(
                        "model=" + reference.getModelCode() + ", color=" + reference.getBodyColorOptionCode()));
        return toRender(vehicleBodyPackage);
    }

    /**
     * 按 packageId 读取 READY 包并重新签发整包与逐图地址。
     *
     * @param packageId 资源包外部标识
     * @return 移动端渲染结果
     */
    public MobileVehicleBodyRenderDto getReadyPackage(String packageId) {
        if (packageId == null || packageId.isBlank()) {
            throw new VehicleBodyPackageNotReadyException("packageId 不能为空");
        }
        VehicleBodyPackage vehicleBodyPackage = vehicleBodyPackageRepository.findByPackageId(packageId)
                .orElseThrow(() -> new VehicleBodyPackageNotReadyException("资源包不存在: " + packageId));
        if (!vehicleBodyPackage.isReady()) {
            throw new VehicleBodyPackageNotReadyException(packageId + " 状态为 "
                    + (vehicleBodyPackage.getStatus() == null ? "UNKNOWN" : vehicleBodyPackage.getStatus().name()));
        }
        return toRender(vehicleBodyPackage);
    }

    private MobileVehicleBodyRenderDto toRender(VehicleBodyPackage vehicleBodyPackage) {
        if (vehicleBodyPackage.getOssObjectId() == null || vehicleBodyPackage.getOssObjectId().isBlank()) {
            // fail-closed：READY 缺少对象标识属数据异常，不得返回空/伪造下载地址
            throw new VehicleBodyOssUnavailableException(
                    "资源包[" + vehicleBodyPackage.getPackageId() + "]缺少私有对象标识，拒绝签发下载地址");
        }
        VehicleBodyPackageDownloadUrl downloadUrl =
                vehicleBodyPackageStorageGateway.createDownloadUrl(vehicleBodyPackage.getOssObjectId());
        return VehicleBodyDomainAssembler.toMobileRender(vehicleBodyPackage, downloadUrl.getDownloadUrl(),
                downloadUrl.getExpiresAt(), VehicleBodyPackageZipBuilder.MANIFEST_SCHEMA_VERSION);
    }

    private VehicleBodyResolvedReference resolveReference(String configurationCode, String modelCode,
                                                          String variantCode, String bodyColorOptionCode) {
        boolean hasConfiguration = configurationCode != null && !configurationCode.isBlank();
        boolean hasExplicit = modelCode != null && !modelCode.isBlank();
        if (hasConfiguration == hasExplicit) {
            throw new VehicleBodyColorUnresolvedException("configurationCode 与显式维度必须二选一且完整");
        }
        if (hasConfiguration) {
            return vehicleBodyReferenceResolver.resolveByConfiguration(configurationCode.trim());
        }
        return vehicleBodyReferenceResolver.resolveByExplicit(modelCode.trim(), variantCode, bodyColorOptionCode);
    }

}
