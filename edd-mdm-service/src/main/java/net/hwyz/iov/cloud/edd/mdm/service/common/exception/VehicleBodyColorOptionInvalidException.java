package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图车身颜色 Option Code 无效异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyColorOptionInvalidException extends MdmBaseException {

    public VehicleBodyColorOptionInvalidException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_COLOR_OPTION_INVALID,
                String.format("车身颜色 Option Code 无效: %s", detail));
        log.warn("车身颜色 Option Code 无效: {}", detail);
    }
}
