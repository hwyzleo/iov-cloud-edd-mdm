package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图文件声明非法异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyAssetFileInvalidException extends MdmBaseException {

    public VehicleBodyAssetFileInvalidException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_ASSET_FILE_INVALID,
                String.format("文件声明、格式或大小非法: %s", detail));
        log.warn("文件声明、格式或大小非法: {}", detail);
    }
}
