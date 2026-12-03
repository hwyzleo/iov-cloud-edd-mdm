package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.assembler.VehicleBodyDomainAssembler;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd.VehicleBodyPackagePublishCmd;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.query.VehicleBodyPackageQuery;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.VehicleBodyPackageResolveResultDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackageIncompleteException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorUnresolvedException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackageNotReadyException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackagePublishConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity.VehicleBodyPackageItem;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyDimensions;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageDownloadUrl;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyResolvedReference;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageSeqRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.VehicleBodyReferenceResolver;
import net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy.VehicleBodySnapshotPolicy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * 车型车体图离线资源包应用服务（Product 子域，MDM-DSN-CR-042 US-140 / F32、F33；MDM-DSN-CR-043 US-141）
 * <p>
 * 发布 = 快照冻结 + 版本分配 + GENERATING 落库（本地事务），ZIP 生成与 OSS 上传由构建 Worker 异步完成；
 * 相同快照幂等返回已有 READY，同作用域存在 GENERATING 时返回当前任务，失败后通过新发布请求重试。
 * 资源包作用域仍为 Model+Color：打包时收纳该色下全部 ACTIVE 适用条件层，条件筛选由客户端按 manifest 完成（包体增大是可接受取舍）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleBodyPackageAppService {

    private final VehicleBodyAssetRepository vehicleBodyAssetRepository;
    private final VehicleBodyPackageRepository vehicleBodyPackageRepository;
    private final VehicleBodyPackageSeqRepository vehicleBodyPackageSeqRepository;
    private final VehicleBodyPackageStorageGateway vehicleBodyPackageStorageGateway;
    private final VehicleBodyReferenceResolver vehicleBodyReferenceResolver;
    private final VehicleBodySnapshotPolicy vehicleBodySnapshotPolicy;
    private final VehicleBodyOperatorResolver vehicleBodyOperatorResolver;

    /**
     * 发布资源包：校验 NORMAL 完整性 → 冻结快照 → 分配版本 → GENERATING。
     *
     * @param cmd 发布命令
     * @return 资源包 DTO（GENERATING 或既有 READY/当前任务）
     */
    @Transactional(rollbackFor = Exception.class)
    public VehicleBodyPackageDto publish(VehicleBodyPackagePublishCmd cmd) {
        String operator = vehicleBodyOperatorResolver.resolve(cmd.getOperator());
        validatePublishCommand(cmd);
        String modelCode = cmd.getModelCode().trim();
        String bodyColorOptionCode = cmd.getBodyColorOptionCode().trim();
        String requestId = cmd.getRequestId().trim();
        vehicleBodyReferenceResolver.validateModelAndVariant(modelCode, null);
        vehicleBodyReferenceResolver.validateBodyColor(bodyColorOptionCode);

        String scopeHash = VehicleBodyDimensions.sha256Hex("modelCode=" + modelCode.length() + ":" + modelCode
                + ";bodyColorOptionCode=" + bodyColorOptionCode.length() + ":" + bodyColorOptionCode + ";");

        VehicleBodyPackage existingRequest = vehicleBodyPackageRepository
                .findByScopeAndRequestId(scopeHash, requestId)
                .orElse(null);
        if (existingRequest != null) {
            if (existingRequest.getStatus() == VehicleBodyPackageStatus.FAILED) {
                throw new VehicleBodyPackagePublishConflictException(
                        "同一 requestId 的发布已失败，请使用新的 requestId 重试: " + requestId);
            }
            log.info("资源包发布幂等返回 packageId={}, status={}", existingRequest.getPackageId(),
                    existingRequest.getStatus());
            return VehicleBodyDomainAssembler.toDto(existingRequest);
        }

        List<VehicleBodyAsset> snapshotAssets = collectSnapshotAssets(modelCode, bodyColorOptionCode);
        assertCompleteness(snapshotAssets, modelCode, bodyColorOptionCode);

        String snapshotHash = vehicleBodySnapshotPolicy.snapshotHash(snapshotAssets);
        VehicleBodyPackage readyWithSameSnapshot = vehicleBodyPackageRepository
                .findReadyBySnapshot(scopeHash, snapshotHash)
                .orElse(null);
        if (readyWithSameSnapshot != null) {
            log.info("相同资源快照已存在 READY 包，幂等返回 packageId={}", readyWithSameSnapshot.getPackageId());
            return VehicleBodyDomainAssembler.toDto(readyWithSameSnapshot);
        }
        VehicleBodyPackage generating = vehicleBodyPackageRepository.findGenerating(scopeHash).orElse(null);
        if (generating != null) {
            log.info("同作用域已有 GENERATING 任务，返回当前任务 packageId={}", generating.getPackageId());
            return VehicleBodyDomainAssembler.toDto(generating);
        }

        long packageVersion = vehicleBodyPackageSeqRepository.nextVersion(scopeHash, operator);
        String packageId = UUID.randomUUID().toString();
        VehicleBodyPackage vehicleBodyPackage = VehicleBodyPackage.createGenerating(packageId, scopeHash, requestId,
                modelCode, bodyColorOptionCode, packageVersion, snapshotHash, operator);
        Date now = new Date();
        for (VehicleBodyAsset asset : snapshotAssets) {
            vehicleBodyPackage.addItem(toSnapItem(vehicleBodyPackage, asset, operator, now));
        }
        try {
            VehicleBodyPackage saved = vehicleBodyPackageRepository.save(vehicleBodyPackage);
            log.info("资源包发布受理 packageId={}, version={}, items={}, operator={}", packageId, packageVersion,
                    saved.getItems().size(), operator);
            return VehicleBodyDomainAssembler.toDto(saved);
        } catch (DuplicateKeyException e) {
            throw new VehicleBodyPackagePublishConflictException(
                    "同作用域并发发布冲突，请稍后重试: model=" + modelCode + ", color=" + bodyColorOptionCode);
        }
    }

    /**
     * 资源包列表（数据库物理分页）。
     *
     * @param query 查询条件
     * @return 资源包列表
     */
    public List<VehicleBodyPackageDto> listPackages(VehicleBodyPackageQuery query) {
        VehicleBodyPackageQuery actual = normalize(query);
        return vehicleBodyPackageRepository.findAll(actual.getPage(), actual.getSize(), actual.getModelCode(),
                        actual.getBodyColorOptionCode(), actual.getStatus()).stream()
                .map(VehicleBodyDomainAssembler::toDto)
                .toList();
    }

    /**
     * 资源包列表计数。
     *
     * @param query 查询条件
     * @return 总数
     */
    public long countPackages(VehicleBodyPackageQuery query) {
        VehicleBodyPackageQuery actual = normalize(query);
        return vehicleBodyPackageRepository.count(actual.getModelCode(), actual.getBodyColorOptionCode(),
                actual.getStatus());
    }

    /**
     * 按 packageId 查询详情（含快照项、摘要与失败原因）。
     *
     * @param packageId 资源包外部标识
     * @return 资源包 DTO
     */
    public VehicleBodyPackageDto getPackage(String packageId) {
        return VehicleBodyDomainAssembler.toDto(loadPackage(packageId));
    }

    /**
     * Service 查询：按 Configuration 或显式维度解析当前 READY 包并签发短期下载地址。
     *
     * @param configurationCode   配置 code
     * @param modelCode           车型 code（显式路径）
     * @param variantCode         版本 code（显式路径，可选）
     * @param bodyColorOptionCode 车身颜色 Option Code（显式路径）
     * @param optionCodes         车辆完整选装 Option Code 集合（可选，本期不参与包定位，仅作为客户端契约预留位）
     * @return 查询结果
     */
    public VehicleBodyPackageResolveResultDto resolve(String configurationCode, String modelCode,
                                                      String variantCode, String bodyColorOptionCode,
                                                      List<String> optionCodes) {
        if (optionCodes != null && !optionCodes.isEmpty()) {
            log.debug("资源包解析收到车辆选装集合（本期不参与包定位，由客户端读 manifest appliesTo 筛选）: {}",
                    optionCodes);
        }
        VehicleBodyResolvedReference reference = resolveReference(configurationCode, modelCode, variantCode,
                bodyColorOptionCode);
        VehicleBodyPackage vehicleBodyPackage = vehicleBodyPackageRepository
                .findLatestReady(reference.scopeHash())
                .orElseThrow(() -> new VehicleBodyPackageNotReadyException(
                        "model=" + reference.getModelCode() + ", color=" + reference.getBodyColorOptionCode()));
        VehicleBodyPackageDownloadUrl downloadUrl =
                vehicleBodyPackageStorageGateway.createDownloadUrl(vehicleBodyPackage.getOssObjectId());
        return VehicleBodyDomainAssembler.toResolveResult(vehicleBodyPackage, reference.getVariantCode(),
                downloadUrl.getDownloadUrl(), downloadUrl.getExpiresAt());
    }

    /**
     * Service 查询：按 packageId 读取 READY 包并重新签发短期下载地址。
     *
     * @param packageId 资源包外部标识
     * @return 查询结果
     */
    public VehicleBodyPackageResolveResultDto getReadyPackage(String packageId) {
        VehicleBodyPackage vehicleBodyPackage = loadPackage(packageId);
        if (!vehicleBodyPackage.isReady()) {
            throw new VehicleBodyPackageNotReadyException(packageId + " 状态为 "
                    + (vehicleBodyPackage.getStatus() == null ? "UNKNOWN" : vehicleBodyPackage.getStatus().name()));
        }
        VehicleBodyPackageDownloadUrl downloadUrl =
                vehicleBodyPackageStorageGateway.createDownloadUrl(vehicleBodyPackage.getOssObjectId());
        return VehicleBodyDomainAssembler.toResolveResult(vehicleBodyPackage, null,
                downloadUrl.getDownloadUrl(), downloadUrl.getExpiresAt());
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

    private List<VehicleBodyAsset> collectSnapshotAssets(String modelCode, String bodyColorOptionCode) {
        // 本期取舍（MDM-DSN-CR-043 §11.3）：仍全收该色下全部条件层，包体增大但不再依赖 MDM 做条件裁剪；
        // 条件筛选在客户端按 manifest 的 appliesTo 完成，确保同一份包可服务该色下所有配置。
        List<VehicleBodyAsset> candidates = vehicleBodyAssetRepository.findActiveByScope(modelCode,
                bodyColorOptionCode);
        List<VehicleBodyAsset> snapshot = new ArrayList<>();
        for (VehicleBodyAsset asset : candidates) {
            if (asset.getAssetRole() == VehicleBodyAssetRole.FULL_IMAGE) {
                if (bodyColorOptionCode.equals(asset.getBodyColorOptionCode())) {
                    snapshot.add(asset);
                }
            } else if (asset.getBodyColorOptionCode() == null
                    || bodyColorOptionCode.equals(asset.getBodyColorOptionCode())) {
                snapshot.add(asset);
            }
        }
        snapshot.sort(Comparator
                .comparing((VehicleBodyAsset asset) -> asset.getAssetRole() == VehicleBodyAssetRole.FULL_IMAGE ? 0 : 1)
                .thenComparing(VehicleBodyAsset::getSortOrder)
                .thenComparing(VehicleBodyAsset::getId));
        return snapshot;
    }

    private void assertCompleteness(List<VehicleBodyAsset> assets, String modelCode, String bodyColorOptionCode) {
        boolean hasNormalFullImage = assets.stream()
                .anyMatch(asset -> asset.getAssetRole() == VehicleBodyAssetRole.FULL_IMAGE
                        && asset.getStateCode() == VehicleBodyState.DEFAULT_STATE
                        && asset.hasCompleteCurrentObject());
        if (!hasNormalFullImage) {
            throw new VehicleBodyPackageIncompleteException(
                    "缺少 Model=" + modelCode + " + Color=" + bodyColorOptionCode
                            + " + MAIN + NORMAL + FULL_IMAGE 的 ACTIVE 资源");
        }
    }

    private VehicleBodyPackageItem toSnapItem(VehicleBodyPackage vehicleBodyPackage, VehicleBodyAsset asset,
                                              String operator, Date now) {
        if (!asset.hasCompleteCurrentObject()) {
            throw new VehicleBodyPackageIncompleteException(
                    "资源[" + asset.getId() + "]缺少已确认的当前对象");
        }
        String packagePath = vehicleBodySnapshotPolicy.packagePath(asset.getId(), asset.getVersion(),
                asset.getCurrentContentType());
        return VehicleBodyPackageItem.builder()
                .packageId(vehicleBodyPackage.getPackageId())
                .assetId(asset.getId())
                .assetVersion(asset.getVersion())
                .modelCode(asset.getModelCode())
                .variantCode(asset.getVariantCode())
                .bodyColorOptionCode(asset.getBodyColorOptionCode())
                .viewCode(asset.getViewCode())
                .stateCode(asset.getStateCode())
                .assetRole(asset.getAssetRole())
                .sortOrder(asset.getSortOrder())
                .appliesToOptionCodes(asset.getAppliesToOptionCodes())
                .appliesToHash(asset.getAppliesToHash())
                .sourceObjectId(asset.getCurrentObjectId())
                .sourceObjectKey(asset.getCurrentObjectKey())
                .sourceAccessUrl(asset.getCurrentAccessUrl())
                .packagePath(packagePath)
                .contentType(asset.getCurrentContentType())
                .sizeBytes(asset.getCurrentSizeBytes())
                .width(asset.getWidth())
                .height(asset.getHeight())
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .rowVersion(0)
                .rowValid(true)
                .build();
    }

    private VehicleBodyPackage loadPackage(String packageId) {
        if (packageId == null || packageId.isBlank()) {
            throw new VehicleBodyPackageNotReadyException("packageId 不能为空");
        }
        return vehicleBodyPackageRepository.findByPackageId(packageId)
                .orElseThrow(() -> new VehicleBodyPackageNotReadyException("资源包不存在: " + packageId));
    }

    private void validatePublishCommand(VehicleBodyPackagePublishCmd cmd) {
        if (cmd == null || cmd.getModelCode() == null || cmd.getModelCode().isBlank()) {
            throw new VehicleBodyPackageIncompleteException("发布命令缺少 modelCode");
        }
        if (cmd.getBodyColorOptionCode() == null || cmd.getBodyColorOptionCode().isBlank()) {
            throw new VehicleBodyPackageIncompleteException("发布命令缺少 bodyColorOptionCode");
        }
        if (cmd.getRequestId() == null || cmd.getRequestId().isBlank()) {
            throw new VehicleBodyPackagePublishConflictException("发布命令缺少 requestId");
        }
    }

    private static VehicleBodyPackageQuery normalize(VehicleBodyPackageQuery query) {
        VehicleBodyPackageQuery actual = query == null ? new VehicleBodyPackageQuery() : query;
        if (actual.getPage() == null || actual.getPage() < 1) {
            actual.setPage(1);
        }
        if (actual.getSize() == null || actual.getSize() < 1) {
            actual.setSize(10);
        }
        return actual;
    }

}
