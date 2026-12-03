package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图资源包缺少必需资源异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyPackageIncompleteException extends MdmBaseException {

    public VehicleBodyPackageIncompleteException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_PACKAGE_INCOMPLETE,
                String.format("资源包缺少必需 NORMAL 整图: %s", detail));
        log.warn("资源包缺少必需 NORMAL 整图: {}", detail);
    }
}
