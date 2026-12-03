package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 叠加层适用选装条件可选范围（MDM-DSN-CR-043 §11.3、§11.6）
 * <p>
 * 下发服务端白名单与单层条件码上限，供 MPT UI 渲染“适用外饰选装”选择器；
 * 白名单可包含附件等外观可见族（如 OF_ACC_SPARE_TIRE），因此不再按族前缀判定。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyOverlayScopeDto {

    /**
     * 单个叠加层允许的适用选装 Option Code 数量上限
     */
    private Integer maxOptionCodes;
    /**
     * 可选选项族（白名单中已存在且为 ACTIVE 的族）
     */
    private List<VehicleBodyOverlayFamilyDto> families;

}
