package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车型车体图资源不存在异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyAssetNotExistException extends MdmBaseException {

    public VehicleBodyAssetNotExistException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_ASSET_NOT_EXIST,
                String.format("车型车体图资源不存在: %s", detail));
        log.warn("车型车体图资源不存在: {}", detail);
    }
}
