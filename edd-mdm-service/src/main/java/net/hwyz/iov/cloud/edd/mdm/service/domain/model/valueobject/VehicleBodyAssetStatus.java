package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

/**
 * 车型车体图资源生命周期状态（Product 子域，MDM-DSN-CR-042 §3.1）
 *
 * @author hwyz_leo
 */
public enum VehicleBodyAssetStatus {
    /**
     * 草稿：DRAFT 允许物理删除
     */
    DRAFT,
    /**
     * 已激活：必须有完整 current 对象
     */
    ACTIVE,
    /**
     * 已停用：保留维度，可通过编辑或激活复用
     */
    INACTIVE
}
