package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图资源包未就绪异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyPackageNotReadyException extends MdmBaseException {

    public VehicleBodyPackageNotReadyException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_PACKAGE_NOT_READY,
                String.format("资源包未就绪: %s", detail));
        log.warn("资源包未就绪: {}", detail);
    }
}
