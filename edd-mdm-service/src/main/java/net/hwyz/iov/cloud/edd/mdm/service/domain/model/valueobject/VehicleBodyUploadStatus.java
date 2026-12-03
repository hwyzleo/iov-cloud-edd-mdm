package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

/**
 * 车型车体图资源上传状态（Product 子域，MDM-DSN-CR-042 §3.2）
 * <p>
 * FAILED 不否定仍存在的旧 current 对象。
 *
 * @author hwyz_leo
 */
public enum VehicleBodyUploadStatus {
    /**
     * 已申请上传授权，等待直传与完成确认
     */
    PENDING,
    /**
     * EDD-OSS 已核验通过
     */
    UPLOADED,
    /**
     * 上传或替换未完成
     */
    FAILED
}
