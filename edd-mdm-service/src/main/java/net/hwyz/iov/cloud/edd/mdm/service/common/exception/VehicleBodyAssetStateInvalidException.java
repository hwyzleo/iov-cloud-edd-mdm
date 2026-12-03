package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图资源状态不允许操作异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyAssetStateInvalidException extends MdmBaseException {

    public VehicleBodyAssetStateInvalidException(String currentState, String action) {
        super(MdmErrorCode.VEHICLE_BODY_ASSET_STATE_INVALID,
                String.format("资源状态[%s]不允许操作: %s", currentState, action));
        log.warn("资源状态[{}]不允许操作: {}", currentState, action);
    }
}
