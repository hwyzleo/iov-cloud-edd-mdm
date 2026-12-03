package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图叠加层适用选装条件冲突异常（812158）
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyOverlayConditionConflictException extends MdmBaseException {

    public VehicleBodyOverlayConditionConflictException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_OVERLAY_CONDITION_CONFLICT,
                String.format("叠加层适用选装条件冲突: %s", detail));
        log.warn("叠加层适用选装条件冲突: {}", detail);
    }
}
