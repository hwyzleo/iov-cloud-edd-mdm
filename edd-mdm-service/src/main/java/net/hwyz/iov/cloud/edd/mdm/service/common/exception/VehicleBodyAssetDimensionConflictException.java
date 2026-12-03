package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车型车体图资源维度冲突异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyAssetDimensionConflictException extends MdmBaseException {

    public VehicleBodyAssetDimensionConflictException(String dimensionHash) {
        super(MdmErrorCode.VEHICLE_BODY_ASSET_DIMENSION_CONFLICT,
                String.format("车型车体图资源维度已存在: %s", dimensionHash));
        log.warn("车型车体图资源维度冲突: {}", dimensionHash);
    }
}
