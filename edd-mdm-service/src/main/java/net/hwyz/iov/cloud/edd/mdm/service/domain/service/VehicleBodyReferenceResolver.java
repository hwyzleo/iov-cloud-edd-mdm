package net.hwyz.iov.cloud.edd.mdm.service.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorOptionInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorUnresolvedException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyModelVariantInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.Configuration;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.Model;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.OptionCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.Variant;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.ConfigurationStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.ModelStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.OptionCodeStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VariantStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyResolvedReference;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.ConfigurationOptionCodeBindingRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.ConfigurationRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.ModelRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.OptionCodeRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VariantRepository;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyOverlayProperties;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 车型车体图引用解析领域服务（Product 子域，MDM-DSN-CR-042 §3.3、F31；MDM-DSN-CR-043 §11.3）
 * <p>
 * 输入二选一：configurationCode，或 modelCode + bodyColorOptionCode（+ 可选 variantCode）。
 * Configuration 路径：Configuration → Variant → Model，并从 Configuration 的 Option Code 绑定中取得
 * optionFamilyCode=OF_EXT_BODY_COLOR 的唯一有效值。禁止从名称、VIN 或文件名推断。
 * 另提供 OVERLAY 适用选装条件的引用校验：Option Code 必须存在、ACTIVE 且选项族在可配置白名单内。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleBodyReferenceResolver {

    /**
     * 车身颜色选项族固定 code（MDM-DSN-CR-042 §3.3）
     */
    public static final String BODY_COLOR_OPTION_FAMILY = "OF_EXT_BODY_COLOR";

    private final ModelRepository modelRepository;
    private final VariantRepository variantRepository;
    private final OptionCodeRepository optionCodeRepository;
    private final ConfigurationRepository configurationRepository;
    private final ConfigurationOptionCodeBindingRepository configurationOptionCodeBindingRepository;
    private final VehicleBodyOverlayProperties vehicleBodyOverlayProperties;

    /**
     * 按 Configuration 解析车型、版本与车身颜色。
     *
     * @param configurationCode Configuration code
     * @return 解析结果
     */
    public VehicleBodyResolvedReference resolveByConfiguration(String configurationCode) {
        Configuration configuration = configurationRepository.findByCode(configurationCode)
                .orElseThrow(() -> new VehicleBodyColorUnresolvedException(
                        "Configuration 不存在: " + configurationCode));
        if (configuration.getStatus() != ConfigurationStatus.ACTIVE) {
            throw new VehicleBodyColorUnresolvedException("Configuration 非 ACTIVE: " + configurationCode);
        }
        Variant variant = variantRepository.findByCode(configuration.getVariantCode())
                .orElseThrow(() -> new VehicleBodyColorUnresolvedException(
                        "Configuration 引用的 Variant 不存在: " + configuration.getVariantCode()));
        if (variant.getStatus() != VariantStatus.ACTIVE) {
            throw new VehicleBodyColorUnresolvedException("Variant 非 ACTIVE: " + variant.getCode());
        }
        List<String> colorOptionCodes = configurationOptionCodeBindingRepository
                .findOptionCodesByConfigurationCodeAndFamily(configurationCode, BODY_COLOR_OPTION_FAMILY);
        if (colorOptionCodes.isEmpty()) {
            throw new VehicleBodyColorUnresolvedException(
                    "Configuration 缺少 " + BODY_COLOR_OPTION_FAMILY + " 绑定: " + configurationCode);
        }
        if (colorOptionCodes.size() > 1) {
            throw new VehicleBodyColorUnresolvedException(
                    "Configuration 存在多个车身颜色绑定: " + configurationCode + " -> " + colorOptionCodes);
        }
        String bodyColorOptionCode = colorOptionCodes.get(0);
        validateModelAndVariant(variant.getModelCode(), variant.getCode());
        validateBodyColor(bodyColorOptionCode);
        return VehicleBodyResolvedReference.builder()
                .modelCode(variant.getModelCode())
                .variantCode(variant.getCode())
                .bodyColorOptionCode(bodyColorOptionCode)
                .build();
    }

    /**
     * 按显式参数解析并校验引用。
     *
     * @param modelCode           车型 code
     * @param variantCode         版本 code，可为空
     * @param bodyColorOptionCode 车身颜色 Option Code
     * @return 解析结果
     */
    public VehicleBodyResolvedReference resolveByExplicit(String modelCode, String variantCode,
                                                          String bodyColorOptionCode) {
        if (modelCode == null || modelCode.isBlank()) {
            throw new VehicleBodyColorUnresolvedException("显式维度缺少 modelCode");
        }
        if (bodyColorOptionCode == null || bodyColorOptionCode.isBlank()) {
            throw new VehicleBodyColorUnresolvedException("显式维度缺少 bodyColorOptionCode");
        }
        validateModelAndVariant(modelCode, variantCode);
        validateBodyColor(bodyColorOptionCode);
        return VehicleBodyResolvedReference.builder()
                .modelCode(modelCode)
                .variantCode(variantCode == null || variantCode.isBlank() ? null : variantCode)
                .bodyColorOptionCode(bodyColorOptionCode)
                .build();
    }

    /**
     * 校验车型与版本引用（存在、ACTIVE、归属一致）。
     *
     * @param modelCode   车型 code
     * @param variantCode 版本 code，可为空
     */
    public void validateModelAndVariant(String modelCode, String variantCode) {
        Model model = modelRepository.findByCode(modelCode)
                .orElseThrow(() -> new VehicleBodyModelVariantInvalidException("Model 不存在: " + modelCode));
        if (model.getStatus() != ModelStatus.ACTIVE) {
            throw new VehicleBodyModelVariantInvalidException("Model 非 ACTIVE: " + modelCode);
        }
        if (variantCode == null || variantCode.isBlank()) {
            return;
        }
        Variant variant = variantRepository.findByCode(variantCode)
                .orElseThrow(() -> new VehicleBodyModelVariantInvalidException(
                        "Variant 不存在: " + variantCode));
        if (variant.getStatus() != VariantStatus.ACTIVE) {
            throw new VehicleBodyModelVariantInvalidException("Variant 非 ACTIVE: " + variantCode);
        }
        if (!modelCode.equals(variant.getModelCode())) {
            throw new VehicleBodyModelVariantInvalidException(
                    "Variant " + variantCode + " 不属于 Model " + modelCode);
        }
    }

    /**
     * 校验车身颜色 Option Code（存在、ACTIVE、属于 OF_EXT_BODY_COLOR）。
     *
     * @param bodyColorOptionCode 车身颜色 Option Code
     */
    public void validateBodyColor(String bodyColorOptionCode) {
        OptionCode optionCode = optionCodeRepository.findByCode(bodyColorOptionCode)
                .orElseThrow(() -> new VehicleBodyColorOptionInvalidException(
                        "Option Code 不存在: " + bodyColorOptionCode));
        if (optionCode.getStatus() != OptionCodeStatus.ACTIVE) {
            throw new VehicleBodyColorOptionInvalidException("Option Code 非 ACTIVE: " + bodyColorOptionCode);
        }
        if (!BODY_COLOR_OPTION_FAMILY.equals(optionCode.getOptionFamilyCode())) {
            throw new VehicleBodyColorOptionInvalidException(
                    "Option Code " + bodyColorOptionCode + " 不属于 " + BODY_COLOR_OPTION_FAMILY
                            + "，实际: " + optionCode.getOptionFamilyCode());
        }
    }

    /**
     * 校验 OVERLAY 适用选装条件中的 Option Code 引用（MDM-DSN-CR-043 §11.3）。
     * <p>
     * 条件码必须存在、为 ACTIVE 且属于允许的选项族白名单（不按 OF_EXT_ 前缀判定，
     * 可包含附件等外观可见族，如 OF_ACC_SPARE_TIRE）；任一不满足返回 812157。
     *
     * @param optionCodes 条件码集合，可为空
     */
    public void validateOverlayConditions(Collection<String> optionCodes) {
        if (optionCodes == null || optionCodes.isEmpty()) {
            return;
        }
        Map<String, OptionCode> byCode = new LinkedHashMap<>();
        for (OptionCode optionCode : optionCodeRepository.findByCodes(new ArrayList<>(optionCodes))) {
            byCode.put(optionCode.getCode(), optionCode);
        }
        List<String> missing = new ArrayList<>();
        List<String> inactive = new ArrayList<>();
        List<String> notAllowed = new ArrayList<>();
        for (String code : optionCodes) {
            if (code == null || code.isBlank()) {
                continue;
            }
            OptionCode optionCode = byCode.get(code.trim());
            if (optionCode == null) {
                missing.add(code);
            } else if (optionCode.getStatus() != OptionCodeStatus.ACTIVE) {
                inactive.add(code + "(" + optionCode.getStatus() + ")");
            } else if (!vehicleBodyOverlayProperties.isAllowedOptionFamily(optionCode.getOptionFamilyCode())) {
                notAllowed.add(code + "(" + optionCode.getOptionFamilyCode() + ")");
            }
        }
        if (!missing.isEmpty() || !inactive.isEmpty() || !notAllowed.isEmpty()) {
            throw new VehicleBodyOverlayConditionInvalidException(
                    "不存在=" + missing + ", 非ACTIVE=" + inactive + ", 非白名单族=" + notAllowed
                            + ", 允许族=" + vehicleBodyOverlayProperties.getAllowedOptionFamilies());
        }
    }

}
