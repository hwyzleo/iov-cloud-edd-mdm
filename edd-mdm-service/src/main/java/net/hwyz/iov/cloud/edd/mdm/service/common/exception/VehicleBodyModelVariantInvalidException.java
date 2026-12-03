package net.hwyz.iov.cloud.edd.mdm.service.common.exception;

import lombok.extern.slf4j.Slf4j;

/**
 * 车体图 Model/Variant 引用无效异常
 *
 * @author hwyz_leo
 */
@Slf4j
public class VehicleBodyModelVariantInvalidException extends MdmBaseException {

    public VehicleBodyModelVariantInvalidException(String detail) {
        super(MdmErrorCode.VEHICLE_BODY_MODEL_VARIANT_INVALID,
                String.format("Model/Variant 引用无效: %s", detail));
        log.warn("Model/Variant 引用无效: {}", detail);
    }
}
