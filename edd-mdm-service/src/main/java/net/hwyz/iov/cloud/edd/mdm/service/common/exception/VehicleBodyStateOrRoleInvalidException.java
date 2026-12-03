package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图固定状态/视角/形态/排序非法异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyStateOrRoleInvalidException extends MdmBaseException {

    public VehicleBodyStateOrRoleInvalidException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_STATE_OR_ROLE_INVALID,
                String.format("车体状态、视角、资源形态或排序非法: %s", detail));
        log.warn("车体状态、视角、资源形态或排序非法: {}", detail);
    }
}
