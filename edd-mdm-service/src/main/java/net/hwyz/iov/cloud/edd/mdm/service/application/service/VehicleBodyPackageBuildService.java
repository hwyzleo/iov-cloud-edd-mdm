package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyObjectTransferGateway;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOssUnavailableException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackagePublishConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageObject;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageUploadTicket;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageRepository;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyPackageProperties;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.zip.VehicleBodyPackageZipBuildResult;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.zip.VehicleBodyPackageZipBuilder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

/**
 * 车型车体图资源包构建服务（Product 子域，MDM-DSN-CR-042 F32）
 * <p>
 * 由构建 Worker 驱动，按 packageId 处理单个 GENERATING 任务：
 * 1) 以 row_version 条件认领任务，保证多实例下同一包只有一个构建者；
 * 2) 流式生成 ZIP 临时文件并计算逐文件与整包 SHA-256（不持有数据库长事务）；
 * 3) 申请 EDD-OSS 私有资源包授权（requestId = packageId，幂等）→ 直传 → 完成核验；
 * 4) 条件更新 READY（失败置 FAILED 并保留稳定原因，既有 READY 不受影响）。
 * <p>
 * Worker 重启后通过扫描 GENERATING 恢复；同一 packageId 在授权有效期内复用同一 OSS 授权，
 * ZIP 条目时间戳取资源包创建时间，保证重建字节稳定、摘要可幂等。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleBodyPackageBuildService {

    /**
     * 稳定失败原因：ZIP 生成失败
     */
    public static final String REASON_ZIP_BUILD_FAILED = "ZIP_BUILD_FAILED";
    /**
     * 稳定失败原因：超过配置的大小上限
     */
    public static final String REASON_PACKAGE_TOO_LARGE = "PACKAGE_TOO_LARGE";
    /**
     * 稳定失败原因：EDD-OSS 私有资源包不可用或核验未通过
     */
    public static final String REASON_OSS_UNAVAILABLE = "OSS_UNAVAILABLE";

    private final VehicleBodyPackageRepository vehicleBodyPackageRepository;
    private final VehicleBodyPackageZipBuilder vehicleBodyPackageZipBuilder;
    private final VehicleBodyPackageStorageGateway vehicleBodyPackageStorageGateway;
    private final VehicleBodyObjectTransferGateway vehicleBodyObjectTransferGateway;
    private final VehicleBodyPackageProperties vehicleBodyPackageProperties;

    /**
     * 操作人字段最大长度（mdm_vehicle_body_package.modify_by VARCHAR(64)）
     */
    private static final int MAX_OPERATOR_LENGTH = 64;

    private final String instanceId = buildInstanceId();

    /**
     * 扫描并构建一批待处理的 GENERATING 资源包。
     *
     * @param batchSize 单批上限
     * @return 实际认领并处理的任务数
     */
    public int buildPending(int batchSize) {
        List<VehicleBodyPackage> pending = vehicleBodyPackageRepository.findPendingBuild(Math.max(1, batchSize));
        int processed = 0;
        for (VehicleBodyPackage vehicleBodyPackage : pending) {
            if (buildOne(vehicleBodyPackage)) {
                processed++;
            }
        }
        return processed;
    }

    /**
     * 构建单个资源包（含认领）。
     *
     * @param candidate 扫描得到的资源包
     * @return true 表示本次认领并处理
     */
    public boolean buildOne(VehicleBodyPackage candidate) {
        if (candidate == null || !candidate.isGenerating()) {
            return false;
        }
        int expectedRowVersion = candidate.getRowVersion() == null ? 0 : candidate.getRowVersion();
        if (!vehicleBodyPackageRepository.claimForBuild(candidate.getPackageId(), expectedRowVersion, instanceId)) {
            log.debug("资源包构建任务已被其他实例认领，跳过 packageId={}", candidate.getPackageId());
            return false;
        }
        VehicleBodyPackage vehicleBodyPackage = vehicleBodyPackageRepository
                .findByPackageId(candidate.getPackageId())
                .orElse(null);
        if (vehicleBodyPackage == null || !vehicleBodyPackage.isGenerating()) {
            return true;
        }
        buildClaimed(vehicleBodyPackage);
        return true;
    }

    private void buildClaimed(VehicleBodyPackage vehicleBodyPackage) {
        String packageId = vehicleBodyPackage.getPackageId();
        VehicleBodyPackageZipBuildResult buildResult = null;
        try {
            buildResult = vehicleBodyPackageZipBuilder.build(vehicleBodyPackage);
            if (buildResult.getSizeBytes() > vehicleBodyPackageProperties.getMaxSizeBytes()) {
                markFailed(vehicleBodyPackage, REASON_PACKAGE_TOO_LARGE);
                return;
            }
            VehicleBodyPackageUploadTicket ticket = vehicleBodyPackageStorageGateway.authorizeUpload(packageId,
                    buildResult.getSizeBytes(), buildResult.getSha256());
            vehicleBodyObjectTransferGateway.upload(ticket, buildResult.getFile(), buildResult.getSizeBytes());
            VehicleBodyPackageObject object = vehicleBodyPackageStorageGateway.completeUpload(ticket.getObjectId());
            vehicleBodyPackage.markReady(object, buildResult.getSizeBytes(), buildResult.getSha256(),
                    buildResult.getManifestSha256(), buildResult.getFileSha256(), instanceId);
            vehicleBodyPackageRepository.save(vehicleBodyPackage);
            log.info("资源包生成完成 packageId={}, version={}, size={}, sha256={}", packageId,
                    vehicleBodyPackage.getPackageVersion(), buildResult.getSizeBytes(), buildResult.getSha256());
        } catch (VehicleBodyPackagePublishConflictException e) {
            log.warn("资源包构建失败 packageId={}, reason={}", packageId, e.getMessage());
            markFailed(vehicleBodyPackage, REASON_PACKAGE_TOO_LARGE);
        } catch (VehicleBodyOssUnavailableException e) {
            log.warn("资源包 OSS 处理失败 packageId={}, reason={}", packageId, e.getMessage());
            markFailed(vehicleBodyPackage, REASON_OSS_UNAVAILABLE);
        } catch (IOException | RuntimeException e) {
            log.error("资源包 ZIP 生成失败 packageId={}", packageId, e);
            markFailed(vehicleBodyPackage, REASON_ZIP_BUILD_FAILED);
        } finally {
            if (buildResult != null && buildResult.getFile() != null) {
                try {
                    Files.deleteIfExists(buildResult.getFile());
                } catch (IOException e) {
                    log.warn("清理临时 ZIP 失败: {}", buildResult.getFile(), e);
                }
            }
        }
    }

    private void markFailed(VehicleBodyPackage vehicleBodyPackage, String reason) {
        try {
            vehicleBodyPackage.markFailed(reason, instanceId);
            vehicleBodyPackageRepository.save(vehicleBodyPackage);
            log.info("资源包置为 FAILED packageId={}, reason={}", vehicleBodyPackage.getPackageId(), reason);
        } catch (RuntimeException e) {
            log.error("资源包置 FAILED 失败 packageId={}", vehicleBodyPackage.getPackageId(), e);
        }
    }

    private static String buildInstanceId() {
        String pid = String.valueOf(ProcessHandle.current().pid());
        String instanceId = "mdm-" + pid + "-" + UUID.randomUUID().toString().substring(0, 8);
        // 构建实例标识写入 modify_by（VARCHAR(64)），必须限制长度
        return instanceId.length() > MAX_OPERATOR_LENGTH
                ? instanceId.substring(0, MAX_OPERATOR_LENGTH) : instanceId;
    }

}
