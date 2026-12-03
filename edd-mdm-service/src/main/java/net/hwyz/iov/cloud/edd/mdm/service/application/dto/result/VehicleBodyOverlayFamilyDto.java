package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 叠加层适用选装条件可选选项族（MDM-DSN-CR-043 §11.3、§11.6）
 * <p>
 * 由服务端白名单（edd.mdm.vehicle-body.overlay.allowed-option-families）下发给 MPT UI，
 * 使前端候选范围与服务端校验完全一致，不在前端按 OF_EXT_ 前缀推断。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyOverlayFamilyDto {

    /**
     * 选项族 code
     */
    private String code;
    /**
     * 选项族英文名
     */
    private String name;
    /**
     * 选项族本地化名
     */
    private String nameLocal;

}
