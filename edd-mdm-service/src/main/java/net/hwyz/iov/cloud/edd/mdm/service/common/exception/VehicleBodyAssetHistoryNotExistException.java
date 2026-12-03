package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图历史快照不存在异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyAssetHistoryNotExistException extends MdmBaseException {

    public VehicleBodyAssetHistoryNotExistException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_ASSET_HISTORY_NOT_EXIST,
                String.format("车体图历史快照不存在: %s", detail));
        log.warn("车体图历史快照不存在: {}", detail);
    }
}
