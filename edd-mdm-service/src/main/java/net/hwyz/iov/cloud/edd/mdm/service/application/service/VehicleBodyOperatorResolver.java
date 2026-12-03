package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import net.hwyz.iov.cloud.framework.security.util.SecurityUtils;
import org.springframework.stereotype.Component;

/**
 * 车型车体图操作人解析器（Product 子域，MDM-DSN-CR-042）
 * <p>
 * 优先使用命令显式传入的操作人；否则取当前登录用户；无安全上下文（后台任务、集成测试）时回退 system。
 *
 * @author hwyz_leo
 */
@Component
public class VehicleBodyOperatorResolver {

    private static final String SYSTEM = "system";

    /**
     * 解析操作人。
     *
     * @param operator 显式操作人，可为空
     * @return 有效操作人
     */
    public String resolve(String operator) {
        if (operator != null && !operator.isBlank()) {
            return operator.trim();
        }
        try {
            String username = SecurityUtils.getUsername();
            if (username != null && !username.isBlank()) {
                return username;
            }
        } catch (RuntimeException ignored) {
            // 无安全上下文时回退系统操作人
        }
        return SYSTEM;
    }

}
