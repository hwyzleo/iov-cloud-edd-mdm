package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

/**
 * 车型车体图离线资源包状态（Product 子域，MDM-DSN-CR-042 §3.2）
 * <p>
 * {@link #READY} 与 {@link #FAILED} 为终态；GENERATING 不修改既有 READY。
 *
 * @author hwyz_leo
 */
public enum VehicleBodyPackageStatus {
    /**
     * 生成中：同作用域最多一个
     */
    GENERATING,
    /**
     * 已就绪：可查询与下载
     */
    READY,
    /**
     * 生成失败：终态，需通过新发布请求重试
     */
    FAILED
}
