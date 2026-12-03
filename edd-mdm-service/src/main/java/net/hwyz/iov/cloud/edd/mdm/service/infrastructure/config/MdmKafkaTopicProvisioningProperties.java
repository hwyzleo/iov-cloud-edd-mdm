package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * MDM Kafka Topic 框架化声明环境参数（对齐 EDD-VMD 的 Topic Provisioning 做法）
 * <p>
 * 由 {@code MdmKafkaTopicDefinitionProvider} 读取，用于构造交给 FW-KAFKA 的
 * {@code KafkaTopicDefinition}（分区数、副本数、cleanup.policy）。
 * 代码只提供开发环境默认值，生产环境通过 Nacos 配置或同名环境变量覆盖：
 * {@code EDD_MDM_KAFKA_TOPIC_PARTITIONS}、{@code EDD_MDM_KAFKA_TOPIC_REPLICAS}、
 * {@code EDD_MDM_KAFKA_TOPIC_CLEANUP_POLICY}。
 * <p>
 * 与 {@link MdmKafkaTopicInitializationProperties} 的关系：后者驱动 MDM 自建的启动预检
 * （CR-041，含 fail-fast 与 Outbox Relay 就绪门禁）；本类只提供框架 Catalog 所需的
 * Topic 元参数，两者使用相同环境变量，保证同一环境下分区/副本一致。
 *
 * @author hwyz_leo
 */
@Data
@Component
@ConfigurationProperties(prefix = "edd.mdm.kafka.topic-provisioning")
public class MdmKafkaTopicProvisioningProperties {

    /**
     * Topic 分区数，默认 3
     */
    private int partitions = 3;

    /**
     * Topic 副本数，默认 1（单节点 broker 适配；生产多副本经配置覆盖）
     */
    private short replicationFactor = 1;

    /**
     * Topic 清理策略（cleanup.policy），默认 delete
     */
    private String cleanupPolicy = "delete";

    /**
     * 构造 Topic 级配置（仅首次创建时使用；已存在 Topic 不执行 alterConfigs）
     *
     * @return Topic 级配置
     */
    public Map<String, String> configs() {
        Map<String, String> configs = new HashMap<>();
        if (cleanupPolicy != null && !cleanupPolicy.isBlank()) {
            configs.put("cleanup.policy", cleanupPolicy);
        }
        return configs;
    }

}
