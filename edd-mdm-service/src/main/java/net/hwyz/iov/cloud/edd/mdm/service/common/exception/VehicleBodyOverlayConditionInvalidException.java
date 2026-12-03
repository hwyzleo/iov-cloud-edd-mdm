package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图叠加层适用选装条件非法异常（812157）
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyOverlayConditionInvalidException extends MdmBaseException {

    public VehicleBodyOverlayConditionInvalidException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_OVERLAY_CONDITION_INVALID,
                String.format("叠加层适用选装条件非法: %s", detail));
        log.warn("叠加层适用选装条件非法: {}", detail);
    }
}
