package net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 车型车体图完整整图解析策略（Product 子域，MDM-DSN-CR-042 §3.4）
 * <p>
 * FULL_IMAGE 在颜色固定的前提下依次查询 ACTIVE 资源：
 * 1) Variant + 指定颜色 + 精确状态；2) Model + 指定颜色 + 精确状态；
 * 3) Variant + 指定颜色 + NORMAL；4) Model + 指定颜色 + NORMAL。
 * 全程保持颜色不变，不跨颜色回退；未命中返回未解析结果。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleBodyResolutionPolicy {

    private final VehicleBodyAssetRepository vehicleBodyAssetRepository;

    /**
     * 解析指定状态下的完整整图。
     *
     * @param modelCode           车型 code
     * @param variantCode         版本 code，可为空
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @param stateCode           目标车体状态
     * @return 命中的资源；未命中返回 empty
     */
    public Optional<VehicleBodyAsset> resolveFullImage(String modelCode, String variantCode,
                                                       String bodyColorOptionCode, VehicleBodyState stateCode) {
        String variant = variantCode == null || variantCode.isBlank() ? null : variantCode;
        VehicleBodyState targetState = stateCode == null ? VehicleBodyState.DEFAULT_STATE : stateCode;
        if (variant != null) {
            Optional<VehicleBodyAsset> variantExact = find(modelCode, variant, bodyColorOptionCode, targetState);
            if (variantExact.isPresent()) {
                return variantExact;
            }
        }
        Optional<VehicleBodyAsset> modelExact = find(modelCode, null, bodyColorOptionCode, targetState);
        if (modelExact.isPresent()) {
            return modelExact;
        }
        if (variant != null && targetState != VehicleBodyState.DEFAULT_STATE) {
            Optional<VehicleBodyAsset> variantNormal = find(modelCode, variant, bodyColorOptionCode,
                    VehicleBodyState.DEFAULT_STATE);
            if (variantNormal.isPresent()) {
                return variantNormal;
            }
        }
        if (targetState != VehicleBodyState.DEFAULT_STATE) {
            Optional<VehicleBodyAsset> modelNormal = find(modelCode, null, bodyColorOptionCode,
                    VehicleBodyState.DEFAULT_STATE);
            if (modelNormal.isPresent()) {
                return modelNormal;
            }
        }
        log.debug("车体图未解析: model={}, variant={}, color={}, state={}", modelCode, variant,
                bodyColorOptionCode, targetState);
        return Optional.empty();
    }

    private Optional<VehicleBodyAsset> find(String modelCode, String variantCode, String bodyColorOptionCode,
                                            VehicleBodyState stateCode) {
        return vehicleBodyAssetRepository.findFirstByDimension(modelCode, variantCode, bodyColorOptionCode,
                VehicleBodyViewCode.MAIN, stateCode, VehicleBodyAssetRole.FULL_IMAGE);
    }

}
