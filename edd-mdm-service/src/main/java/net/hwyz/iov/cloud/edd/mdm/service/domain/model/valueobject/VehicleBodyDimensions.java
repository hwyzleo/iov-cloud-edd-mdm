package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import lombok.Getter;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyStateOrRoleInvalidException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * 车型车体图资源唯一维度七元组（Product 子域，MDM-DSN-CR-042 §3.1、§4.1）
 * <p>
 * 维度为 modelCode + variantCode? + bodyColorOptionCode? + viewCode + stateCode + assetRole + sortOrder。
 * dimensionHash 采用带长度前缀的 UTF-8 规范化编码，空 Variant/Color 使用显式 NULL 标记，避免拼接歧义。
 * 构造即校验固定值：视角、角色、状态必须合法；FULL_IMAGE 的颜色必填且 sortOrder 固定 0，OVERLAY 的 sortOrder 非负。
 *
 * @author hwyz_leo
 */
@Getter
public class VehicleBodyDimensions {

    private static final String NULL_MARKER = "NULL";

    private final String modelCode;
    private final String variantCode;
    private final String bodyColorOptionCode;
    private final VehicleBodyViewCode viewCode;
    private final VehicleBodyState stateCode;
    private final VehicleBodyAssetRole assetRole;
    private final Integer sortOrder;

    private VehicleBodyDimensions(String modelCode, String variantCode, String bodyColorOptionCode,
                                  VehicleBodyViewCode viewCode, VehicleBodyState stateCode,
                                  VehicleBodyAssetRole assetRole, Integer sortOrder) {
        this.modelCode = requireText(modelCode, "modelCode");
        this.variantCode = blankToNull(variantCode);
        this.bodyColorOptionCode = blankToNull(bodyColorOptionCode);
        this.viewCode = Objects.requireNonNull(viewCode, "viewCode must not be null");
        this.stateCode = Objects.requireNonNull(stateCode, "stateCode must not be null");
        this.assetRole = Objects.requireNonNull(assetRole, "assetRole must not be null");
        if (assetRole == VehicleBodyAssetRole.FULL_IMAGE) {
            if (this.bodyColorOptionCode == null) {
                throw new VehicleBodyStateOrRoleInvalidException("FULL_IMAGE 必须指定车身颜色 Option Code");
            }
            if (sortOrder == null || sortOrder != 0) {
                throw new VehicleBodyStateOrRoleInvalidException("FULL_IMAGE 的 sortOrder 必须固定为 0");
            }
            this.sortOrder = 0;
        } else {
            if (sortOrder == null || sortOrder < 0) {
                throw new VehicleBodyStateOrRoleInvalidException("OVERLAY 的 sortOrder 必须为非负整数");
            }
            this.sortOrder = sortOrder;
        }
    }

    /**
     * 创建并校验资源维度。
     *
     * @param modelCode          车型 code，必填
     * @param variantCode        版本 code，可选
     * @param bodyColorOptionCode 车身颜色 Option Code，FULL_IMAGE 必填
     * @param viewCode           视角，本期仅 MAIN
     * @param stateCode          固定车体状态
     * @param assetRole          资源形态
     * @param sortOrder          叠加层顺序
     * @return 维度值对象
     */
    public static VehicleBodyDimensions of(String modelCode, String variantCode, String bodyColorOptionCode,
                                           VehicleBodyViewCode viewCode, VehicleBodyState stateCode,
                                           VehicleBodyAssetRole assetRole, Integer sortOrder) {
        return new VehicleBodyDimensions(modelCode, variantCode, bodyColorOptionCode, viewCode, stateCode, assetRole,
                sortOrder);
    }

    /**
     * 判断是否为完整整图。
     *
     * @return true 表示 FULL_IMAGE
     */
    public boolean isFullImage() {
        return assetRole == VehicleBodyAssetRole.FULL_IMAGE;
    }

    /**
     * 计算规范化维度摘要（SHA-256 小写十六进制，64 字符）。
     *
     * @return dimensionHash
     */
    public String hash() {
        return sha256Hex(canonical());
    }

    /**
     * 生成带长度前缀的规范化维度串；空值使用显式 NULL 标记。
     *
     * @return 规范化串
     */
    public String canonical() {
        StringBuilder builder = new StringBuilder(256);
        appendField(builder, "modelCode", modelCode);
        appendField(builder, "variantCode", variantCode);
        appendField(builder, "bodyColorOptionCode", bodyColorOptionCode);
        appendField(builder, "viewCode", viewCode.name());
        appendField(builder, "stateCode", stateCode.name());
        appendField(builder, "assetRole", assetRole.name());
        appendField(builder, "sortOrder", String.valueOf(sortOrder));
        return builder.toString();
    }

    private static void appendField(StringBuilder builder, String name, String value) {
        builder.append(name).append('=');
        if (value == null) {
            builder.append(NULL_MARKER);
        } else {
            builder.append(value.length()).append(':').append(value);
        }
        builder.append(';');
    }

    /**
     * 计算字符串的 SHA-256 小写十六进制摘要。
     *
     * @param value 原文
     * @return 摘要
     */
    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new VehicleBodyStateOrRoleInvalidException(field + " 不能为空");
        }
        return value.trim();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}
