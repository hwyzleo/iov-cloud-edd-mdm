package net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.OptionCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.OptionCodeRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 车型车体图完整整图与叠加层解析策略（Product 子域，MDM-DSN-CR-042 §3.4；MDM-DSN-CR-043 §11.3）
 * <p>
 * FULL_IMAGE 在颜色固定的前提下依次查询 ACTIVE 资源：
 * 1) Variant + 指定颜色 + 精确状态；2) Model + 指定颜色 + 精确状态；
 * 3) Variant + 指定颜色 + NORMAL；4) Model + 指定颜色 + NORMAL。
 * 全程保持颜色不变，不跨颜色回退；未命中返回未解析结果。
 * <p>
 * OVERLAY 按车辆完整选装集合解析：条件全部命中 → 按 sortOrder 升序 → 同族互斥只取一条；
 * 同族且 sortOrder 相同时无法判定，返回 812158。MDM 不合成图片，只输出适用层清单。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleBodyResolutionPolicy {

    private final VehicleBodyAssetRepository vehicleBodyAssetRepository;
    private final OptionCodeRepository optionCodeRepository;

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

    /**
     * 解析指定状态与车辆选装集合下应叠加的 OVERLAY 层（MDM-DSN-CR-043 §11.3）。
     * <p>
     * 规则：①条件全部命中才叠加（无条件的层对所有配置生效）；②同族互斥只取 sortOrder 最小的一条；
     * ③同族且 sortOrder 相同无法判定时返回 812158。
     *
     * @param modelCode           车型 code
     * @param variantCode         版本 code，可为空
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @param stateCode           目标车体状态
     * @param vehicleOptionCodes  车辆完整选装 Option Code 集合，可为空
     * @return 应叠加的层（sortOrder 升序）
     */
    public List<VehicleBodyAsset> resolveOverlay(String modelCode, String variantCode, String bodyColorOptionCode,
                                                 VehicleBodyState stateCode,
                                                 Collection<String> vehicleOptionCodes) {
        VehicleBodyState targetState = stateCode == null ? VehicleBodyState.DEFAULT_STATE : stateCode;
        String variant = variantCode == null || variantCode.isBlank() ? null : variantCode;
        List<VehicleBodyAsset> candidates = vehicleBodyAssetRepository
                .findActiveOverlays(modelCode, bodyColorOptionCode).stream()
                .filter(asset -> asset.getStateCode() == targetState)
                .filter(asset -> variant == null ? asset.getVariantCode() == null
                        : variant.equals(asset.getVariantCode()))
                .sorted(Comparator.comparing(VehicleBodyAsset::getSortOrder)
                        .thenComparing(VehicleBodyAsset::getId))
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }
        Map<String, String> familyByCode = familyByCode(candidates);
        Map<String, VehicleBodyAsset> familyOwner = new HashMap<>();
        List<VehicleBodyAsset> resolved = new ArrayList<>();
        for (VehicleBodyAsset asset : candidates) {
            VehicleBodyOverlayCondition condition = asset.overlayCondition();
            if (condition != null && !condition.matches(vehicleOptionCodes)) {
                continue;
            }
            Set<String> families = familiesOf(condition, familyByCode);
            String ownerFamily = families.stream().filter(familyOwner::containsKey).findFirst().orElse(null);
            if (ownerFamily != null) {
                VehicleBodyAsset owner = familyOwner.get(ownerFamily);
                if (Objects.equals(owner.getSortOrder(), asset.getSortOrder())) {
                    throw new VehicleBodyOverlayConditionConflictException(
                            "同族互斥图层 sortOrder 相同无法判定: family=" + ownerFamily
                                    + ", assets=" + owner.getId() + "/" + asset.getId());
                }
                continue;
            }
            resolved.add(asset);
            families.forEach(family -> familyOwner.put(family, asset));
        }
        log.debug("车体图叠加层解析: model={}, variant={}, color={}, state={}, overlays={}", modelCode, variant,
                bodyColorOptionCode, targetState, resolved.stream().map(VehicleBodyAsset::getId).toList());
        return resolved;
    }

    private Map<String, String> familyByCode(List<VehicleBodyAsset> candidates) {
        Set<String> codes = new HashSet<>();
        for (VehicleBodyAsset asset : candidates) {
            VehicleBodyOverlayCondition condition = asset.overlayCondition();
            if (condition != null) {
                codes.addAll(condition.getOptionCodes());
            }
        }
        Map<String, String> familyByCode = new HashMap<>();
        if (codes.isEmpty()) {
            return familyByCode;
        }
        for (OptionCode optionCode : optionCodeRepository.findByCodes(new ArrayList<>(codes))) {
            familyByCode.put(optionCode.getCode(), optionCode.getOptionFamilyCode());
        }
        return familyByCode;
    }

    private static Set<String> familiesOf(VehicleBodyOverlayCondition condition, Map<String, String> familyByCode) {
        Set<String> families = new HashSet<>();
        if (condition == null) {
            return families;
        }
        for (String code : condition.getOptionCodes()) {
            String family = familyByCode.get(code);
            if (family != null) {
                families.add(family);
            }
        }
        return families;
    }

}
