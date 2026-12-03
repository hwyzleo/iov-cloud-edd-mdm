package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

/**
 * 车型车体图资源历史操作类型（Product 子域，MDM-DSN-CR-042 §4.2）
 *
 * @author hwyz_leo
 */
public enum VehicleBodyOperationType {
    CREATE,
    UPLOAD,
    REPLACE,
    UPDATE,
    ACTIVATE,
    DEACTIVATE,
    DELETE
}
