package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图资源包发布幂等或并发冲突异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyPackagePublishConflictException extends MdmBaseException {

    public VehicleBodyPackagePublishConflictException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_PACKAGE_PUBLISH_CONFLICT,
                String.format("资源包发布冲突: %s", detail));
        log.warn("资源包发布冲突: {}", detail);
    }
}
