package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图资源引用存在异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyReferenceExistsException extends MdmBaseException {

    public VehicleBodyReferenceExistsException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_REFERENCE_EXISTS,
                String.format("被车体图资源引用，禁止停用或删除: %s", detail));
        log.warn("被车体图资源引用，禁止停用或删除: {}", detail);
    }
}
