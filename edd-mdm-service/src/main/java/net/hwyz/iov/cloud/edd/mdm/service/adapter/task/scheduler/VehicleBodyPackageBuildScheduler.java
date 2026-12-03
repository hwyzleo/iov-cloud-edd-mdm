package net.hwyz.iov.cloud.edd.mdm.service.adapter.task.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.service.VehicleBodyPackageBuildService;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyPackageProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 车型车体图资源包构建 Worker（Product 子域，MDM-DSN-CR-042 F32）
 * <p>
 * 定时扫描 GENERATING 资源包并驱动 ZIP 生成与 EDD-OSS 上传；多实例通过行级认领互斥。
 * Worker 重启后自动恢复未完成任务，不产生重复 OSS 对象（requestId = packageId 幂等）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleBodyPackageBuildScheduler {

    private final VehicleBodyPackageBuildService vehicleBodyPackageBuildService;
    private final VehicleBodyPackageProperties vehicleBodyPackageProperties;

    /**
     * 扫描并构建待处理的资源包。
     */
    @Scheduled(fixedDelayString = "${edd.mdm.vehicle-body.package.worker-fixed-delay-ms:5000}")
    public void buildPendingPackages() {
        if (!vehicleBodyPackageProperties.isWorkerEnabled()) {
            return;
        }
        try {
            int processed = vehicleBodyPackageBuildService.buildPending(
                    vehicleBodyPackageProperties.getWorkerBatchSize());
            if (processed > 0) {
                log.info("车型车体图资源包构建 Worker 本轮处理 {} 个任务", processed);
            }
        } catch (RuntimeException e) {
            log.error("车型车体图资源包构建 Worker 执行失败", e);
        }
    }

}
