package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * 车型车体图资源包参数（Product 子域，MDM-DSN-CR-042 F32）
 * <p>
 * 控制打包大小上限、EDD-OSS 私有资源包上传授权 TTL 与构建 Worker 行为。
 * maxSizeBytes 必须不大于 EDD-OSS 私有资源包单对象上限（默认 512 MiB），否则 OSS 侧会拒绝授权；
 * uploadTtlSeconds 不得大于 EDD-OSS 允许的最大授权 TTL（默认上限 3600 秒）。
 * <p>
 * 打包顺序：先流式生成 ZIP 临时文件并计算整包 SHA-256，再申请 OSS 授权，使授权 TTL 只覆盖直传与核验窗口。
 *
 * @author hwyz_leo
 */
@Data
@Component
@ConfigurationProperties(prefix = "edd.mdm.vehicle-body.package")
public class VehicleBodyPackageProperties {

    /**
     * 整包大小上限，默认 64 MiB（必须不大于 EDD-OSS 私有资源包上限）
     */
    private long maxSizeBytes = 64L * 1024 * 1024;

    /**
     * 私有资源包上传授权 TTL 秒数，默认 900（EDD-OSS 默认值），上限 3600
     */
    private Integer uploadTtlSeconds = 900;

    /**
     * 是否启用构建 Worker
     */
    private boolean workerEnabled = true;

    /**
     * 构建 Worker 扫描间隔毫秒数
     */
    private long workerFixedDelayMs = 5000;

    /**
     * 构建 Worker 单批扫描数量
     */
    private int workerBatchSize = 5;

    /**
     * 打包临时目录，缺省使用系统临时目录
     */
    private Path tempDirectory;

}
