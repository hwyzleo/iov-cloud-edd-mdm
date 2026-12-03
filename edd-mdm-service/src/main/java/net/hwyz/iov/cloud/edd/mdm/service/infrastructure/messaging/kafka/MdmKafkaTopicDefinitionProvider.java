package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.messaging.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.MdmKafkaTopicProperties;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.MdmKafkaTopicProvisioningProperties;
import net.hwyz.iov.cloud.framework.kafka.topic.KafkaTopicDefinition;
import net.hwyz.iov.cloud.framework.kafka.topic.KafkaTopicDefinitionProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * MDM Kafka Topic 定义提供者（对齐 EDD-VMD 的 {@code VmdKafkaTopicDefinitionProvider}）
 * <p>
 * 向 FW-KAFKA 声明 MDM 作为生产者拥有的全部 {@code mdm.*} Topic，由框架统一完成
 * Catalog 合并、存在性预检、幂等创建、后台重试与就绪状态传播；MDM 不再只依赖自建
 * {@link MdmKafkaTopicInitializer}（CR-041），从而避免框架 Catalog 为空导致启动失败。
 * <p>
 * Topic 名称唯一来源为 {@link MdmKafkaTopicProperties#producerTopics()}（19 个生产 Topic，
 * 语义键 → {@code mdm.*} 目录名），禁止在本类复制或拼接 Topic 名称；
 * 分区数、副本数与 cleanup.policy 由 {@link MdmKafkaTopicProvisioningProperties} 注入。
 * <p>
 * 当前 EDD-MDM 无消费 Topic：{@link MdmKafkaTopicProperties#consumerTopics()} 为空，
 * 因此本类不声明 {@code CONSUMER_ONLY} 目录，消费 Topic 生命周期归其生产者。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MdmKafkaTopicDefinitionProvider implements KafkaTopicDefinitionProvider {

    private final MdmKafkaTopicProperties topicProperties;
    private final MdmKafkaTopicProvisioningProperties provisioningProperties;

    @Override
    public Collection<KafkaTopicDefinition> topicDefinitions() {
        List<String> producerTopics = topicProperties.producerTopics();
        List<KafkaTopicDefinition> definitions = new ArrayList<>(producerTopics.size());
        for (String topicName : producerTopics) {
            definitions.add(new KafkaTopicDefinition(
                    topicName,
                    provisioningProperties.getPartitions(),
                    provisioningProperties.getReplicationFactor(),
                    provisioningProperties.configs()));
        }
        log.info("MDM 向 FW-KAFKA 声明 {} 个生产 Topic（partitions={}, replicas={}, cleanup.policy={}）",
                definitions.size(), provisioningProperties.getPartitions(),
                provisioningProperties.getReplicationFactor(), provisioningProperties.getCleanupPolicy());
        return definitions;
    }

}
