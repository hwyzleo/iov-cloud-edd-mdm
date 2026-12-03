package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图车身颜色未解析异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyColorUnresolvedException extends MdmBaseException {

    public VehicleBodyColorUnresolvedException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_COLOR_UNRESOLVED,
                String.format("车身颜色未能解析: %s", detail));
        log.warn("车身颜色未能解析: {}", detail);
    }
}
