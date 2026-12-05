package net.hwyz.iov.cloud.edd.mdm.api.vo.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 车体图移动端解析响应（MDM-DSN-CR-044 §2.1 / US-142）
 * <p>
 * 与 Service 端 {@link VehicleBodyPackageResolveResponse} 刻意分离：移动端只下发渲染所需字段，
 * 不暴露 sourceObjectKey、ossObjectId、createBy、failureReason 等内部字段，也不下发包内路径。
 * downloadUrl 与 imageUrl 均为短期/前置签名凭证，不是资源永久标识；客户端以 packageId + packageVersion + sha256
 * 作为缓存键与完整性校验依据。无 READY 返回 812155，颜色未解析返回 812151，OSS 故障返回 812154。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MobileVehicleBodyResolveResponse {

    /**
     * 整包离线缓存信息，JSON 键固定为 package
     */
    @JsonProperty("package")
    private PackageView packageInfo;
    /**
     * 实时渲染清单
     */
    private ManifestView manifest;

    /**
     * 整包离线缓存视图
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PackageView {

        /**
         * 资源包外部标识
         */
        private String packageId;
        /**
         * 作用域内版本号
         */
        private Long packageVersion;
        /**
         * 整包 SHA-256
         */
        private String sha256;
        /**
         * manifest.json SHA-256
         */
        private String manifestSha256;
        /**
         * 整包短期下载地址
         */
        private String downloadUrl;
        /**
         * 下载地址过期时间，epoch milliseconds
         */
        private Long downloadExpiresAt;

    }

    /**
     * 渲染清单视图
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ManifestView {

        /**
         * manifest schema 版本，与 ZIP 内 manifest.json 一致
         */
        private Integer schemaVersion;
        /**
         * 逐图渲染项
         */
        private List<AssetView> assets;

    }

    /**
     * 逐图渲染项视图
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AssetView {

        /**
         * 资源主键
         */
        private Long assetId;
        /**
         * 资源版本
         */
        private Integer assetVersion;
        /**
         * 版本 code，可为空
         */
        private String variantCode;
        /**
         * 视角
         */
        private String viewCode;
        /**
         * 车体状态
         */
        private String stateCode;
        /**
         * 资源形态（FULL_IMAGE / OVERLAY）
         */
        private String assetRole;
        /**
         * 叠加顺序
         */
        private Integer sortOrder;
        /**
         * 适用选装条件，无条件下为空数组
         */
        private List<String> appliesTo;
        /**
         * 图片宽度
         */
        private Integer width;
        /**
         * 图片高度
         */
        private Integer height;
        /**
         * 图片字节数
         */
        private Long sizeBytes;
        /**
         * 图片 SHA-256
         */
        private String sha256;
        /**
         * 逐图访问地址（公有读，与包内图片同源）
         */
        private String imageUrl;

    }

}
