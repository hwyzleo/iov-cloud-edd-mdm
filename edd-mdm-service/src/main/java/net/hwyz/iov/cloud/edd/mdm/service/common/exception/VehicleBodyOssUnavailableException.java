package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * EDD-OSS 车体图存储服务不可用异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyOssUnavailableException extends MdmBaseException {

    public VehicleBodyOssUnavailableException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_OSS_UNAVAILABLE,
                String.format("EDD-OSS 服务不可用: %s", detail));
        log.warn("EDD-OSS 服务不可用: {}", detail);
    }
}
