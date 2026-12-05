package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 车体图移动端渲染结果（MDM-DSN-CR-044 §2.1 / US-142）
 * <p>
 * 同一份不可变 READY 快照派生两部分：整包离线缓存信息 + 实时渲染清单。
 * 仅下发渲染所需字段，内部字段（sourceObjectKey、ossObjectId、createBy、failureReason）不得进入本 DTO。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MobileVehicleBodyRenderDto {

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
     * 整包短期下载地址（不落库、不写日志）
     */
    private String downloadUrl;
    /**
     * 下载地址过期时间，epoch milliseconds
     */
    private Long downloadExpiresAt;
    /**
     * manifest schema 版本，与 ZIP 内 manifest.json 一致
     */
    private Integer manifestSchemaVersion;
    /**
     * 逐图渲染项
     */
    private List<MobileVehicleBodyAssetDto> assets;

}
