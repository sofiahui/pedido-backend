package cl.duocuc.pedidos360.kafkaadmin.service;

import cl.duocuc.pedidos360.kafkaadmin.config.AdminProperties;
import cl.duocuc.pedidos360.kafkaadmin.dto.ClusterInfo;
import cl.duocuc.pedidos360.kafkaadmin.dto.CreateTopicRequest;
import cl.duocuc.pedidos360.kafkaadmin.dto.GroupInfo;
import cl.duocuc.pedidos360.kafkaadmin.dto.GroupSummary;
import cl.duocuc.pedidos360.kafkaadmin.dto.ResetOffsetsRequest;
import cl.duocuc.pedidos360.kafkaadmin.dto.TopicInfo;
import cl.duocuc.pedidos360.kafkaadmin.dto.UpdateTopicConfigRequest;
import cl.duocuc.pedidos360.kafkaadmin.exception.InvalidOperationException;
import cl.duocuc.pedidos360.kafkaadmin.exception.ResourceConflictException;
import cl.duocuc.pedidos360.kafkaadmin.exception.ResourceNotFoundException;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.ConsumerGroupDescription;
import org.apache.kafka.clients.admin.ListOffsetsResult;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.ConsumerGroupState;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.errors.GroupIdNotFoundException;
import org.apache.kafka.common.errors.GroupNotEmptyException;
import org.apache.kafka.common.errors.InvalidConfigurationException;
import org.apache.kafka.common.errors.InvalidPartitionsException;
import org.apache.kafka.common.errors.InvalidReplicationFactorException;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Toda la lógica de administración de Kafka, sobre AdminClient. */
@Service
public class KafkaAdminService {

    private static final Logger log = LoggerFactory.getLogger(KafkaAdminService.class);
    private static final long TIMEOUT_SECONDS = 15;
    private static final Set<String> VISIBLE_CONFIGS =
            Set.of("cleanup.policy", "retention.ms", "min.insync.replicas", "unclean.leader.election.enable");

    private final AdminClient admin;
    private final AdminProperties props;

    public KafkaAdminService(AdminClient admin, AdminProperties props) {
        this.admin = admin;
        this.props = props;
    }

    // ------------------------------------------------------------- cluster

    public ClusterInfo cluster() {
        var result = admin.describeCluster();
        Node controller = await(result.controller());
        List<ClusterInfo.Broker> brokers = await(result.nodes()).stream()
                .map(n -> new ClusterInfo.Broker(n.id(), n.host(), n.port()))
                .sorted(Comparator.comparingInt(ClusterInfo.Broker::id))
                .toList();
        return new ClusterInfo(await(result.clusterId()), controller.id(), brokers);
    }

    // ------------------------------------------------------------- topics

    public List<String> listTopics() {
        return await(admin.listTopics().names()).stream().sorted().toList();
    }

    public TopicInfo describeTopic(String name) {
        TopicDescription description = describe(name);
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        var config = await(admin.describeConfigs(List.of(resource)).all()).get(resource);

        Map<String, String> visible = new TreeMap<>();
        config.entries().stream()
                .filter(e -> VISIBLE_CONFIGS.contains(e.name()))
                .forEach(e -> visible.put(e.name(), e.value()));

        List<TopicInfo.Partition> partitions = description.partitions().stream()
                .map(p -> new TopicInfo.Partition(p.partition(),
                        p.leader() == null ? -1 : p.leader().id(),
                        p.replicas().stream().map(Node::id).toList(),
                        p.isr().stream().map(Node::id).toList()))
                .toList();

        return new TopicInfo(name, partitions.size(),
                partitions.isEmpty() ? 0 : partitions.get(0).replicas().size(), partitions, visible);
    }

    public TopicInfo createTopic(CreateTopicRequest request) {
        if (request.name().startsWith("__")) {
            throw new ResourceConflictException("El prefijo '__' está reservado para tópicos internos de Kafka");
        }
        Map<String, String> config = new LinkedHashMap<>();
        if (request.retentionMs() != null) {
            config.put("retention.ms", String.valueOf(request.retentionMs()));
        }
        if (request.cleanupPolicy() != null) {
            config.put("cleanup.policy", request.cleanupPolicy());
        }
        if (request.minInsyncReplicas() != null) {
            if (request.minInsyncReplicas() > request.replicationFactor()) {
                throw new InvalidOperationException("minInsyncReplicas no puede superar replicationFactor");
            }
            config.put("min.insync.replicas", String.valueOf(request.minInsyncReplicas()));
        }
        NewTopic topic = new NewTopic(request.name(), request.partitions(), request.replicationFactor()).configs(config);
        await(admin.createTopics(List.of(topic)).all());
        log.info("Tópico creado: {} (particiones={}, réplicas={})",
                request.name(), request.partitions(), request.replicationFactor());
        return new TopicInfo(request.name(), request.partitions(), request.replicationFactor(), List.of(), config);
    }

    public TopicInfo updateConfig(String name, UpdateTopicConfigRequest request) {
        List<AlterConfigOp> operations = new ArrayList<>();
        add(operations, "retention.ms", request.retentionMs());
        add(operations, "cleanup.policy", request.cleanupPolicy());
        add(operations, "min.insync.replicas", request.minInsyncReplicas());
        if (operations.isEmpty()) {
            throw new InvalidOperationException("Indique al menos un valor: retentionMs, cleanupPolicy o minInsyncReplicas");
        }
        describe(name);
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        await(admin.incrementalAlterConfigs(Map.of(resource, operations)).all());
        log.info("Configuración actualizada en {}: {}", name, request);
        return describeTopic(name);
    }

    public TopicInfo addPartitions(String name, int partitions) {
        int current = describe(name).partitions().size();
        if (partitions <= current) {
            throw new InvalidOperationException(
                    "El tópico ya tiene " + current + " particiones y Kafka solo permite aumentarlas");
        }
        await(admin.createPartitions(Map.of(name, NewPartitions.increaseTo(partitions))).all());
        log.info("Particiones de {} aumentadas de {} a {}", name, current, partitions);
        return describeTopic(name);
    }

    public void deleteTopic(String name) {
        if (props.isProtected(name)) {
            throw new ResourceConflictException("El tópico '" + name + "' es del sistema y no se puede eliminar");
        }
        await(admin.deleteTopics(List.of(name)).all());
        log.info("Tópico eliminado: {}", name);
    }

    // ------------------------------------------------------ consumer groups

    public List<GroupSummary> listGroups() {
        return await(admin.listConsumerGroups().all()).stream()
                .map(g -> new GroupSummary(g.groupId(), g.state().map(Enum::toString).orElse("desconocido")))
                .sorted(Comparator.comparing(GroupSummary::groupId))
                .toList();
    }

    public GroupInfo describeGroup(String groupId) {
        ConsumerGroupDescription description = group(groupId);
        Map<TopicPartition, OffsetAndMetadata> committed =
                await(admin.listConsumerGroupOffsets(groupId).partitionsToOffsetAndMetadata());

        Map<TopicPartition, OffsetSpec> latest = new LinkedHashMap<>();
        committed.keySet().forEach(tp -> latest.put(tp, OffsetSpec.latest()));
        Map<TopicPartition, ListOffsetsResult.ListOffsetsResultInfo> end =
                latest.isEmpty() ? Map.of() : await(admin.listOffsets(latest).all());

        List<GroupInfo.PartitionOffset> offsets = committed.entrySet().stream()
                .filter(e -> e.getValue() != null)
                .map(e -> {
                    long current = e.getValue().offset();
                    long last = end.containsKey(e.getKey()) ? end.get(e.getKey()).offset() : current;
                    return new GroupInfo.PartitionOffset(e.getKey().topic(), e.getKey().partition(), current, last,
                            Math.max(0, last - current));
                })
                .sorted(Comparator.comparing(GroupInfo.PartitionOffset::topic)
                        .thenComparingInt(GroupInfo.PartitionOffset::partition))
                .toList();

        List<GroupInfo.Member> members = description.members().stream()
                .map(m -> new GroupInfo.Member(m.clientId(), m.host(),
                        m.assignment().topicPartitions().stream().map(TopicPartition::toString).sorted().toList()))
                .toList();

        return new GroupInfo(groupId, description.state().toString(), description.partitionAssignor(), members,
                offsets.stream().mapToLong(GroupInfo.PartitionOffset::lag).sum(), offsets);
    }

    /** Mueve los offsets de un grupo detenido, para reprocesar (earliest) o saltar lo pendiente (latest). */
    public GroupInfo resetOffsets(String groupId, ResetOffsetsRequest request) {
        ConsumerGroupDescription description = group(groupId);
        if (description.state() != ConsumerGroupState.EMPTY) {
            throw new ResourceConflictException(
                    "Detenga los consumidores del grupo '" + groupId + "' antes de mover sus offsets");
        }
        OffsetSpec spec = "earliest".equals(request.to()) ? OffsetSpec.earliest() : OffsetSpec.latest();
        Map<TopicPartition, OffsetSpec> wanted = new LinkedHashMap<>();
        describe(request.topic()).partitions()
                .forEach(p -> wanted.put(new TopicPartition(request.topic(), p.partition()), spec));

        Map<TopicPartition, OffsetAndMetadata> target = new LinkedHashMap<>();
        await(admin.listOffsets(wanted).all())
                .forEach((tp, info) -> target.put(tp, new OffsetAndMetadata(info.offset())));
        await(admin.alterConsumerGroupOffsets(groupId, target).all());
        log.info("Offsets del grupo {} en {} movidos a {}", groupId, request.topic(), request.to());
        return describeGroup(groupId);
    }

    public void deleteGroup(String groupId) {
        group(groupId);
        await(admin.deleteConsumerGroups(List.of(groupId)).all());
        log.info("Consumer group eliminado: {}", groupId);
    }

    // ---------------------------------------------------------- auxiliares

    private TopicDescription describe(String name) {
        return await(admin.describeTopics(List.of(name)).allTopicNames()).get(name);
    }

    private ConsumerGroupDescription group(String groupId) {
        ConsumerGroupDescription description =
                await(admin.describeConsumerGroups(List.of(groupId)).all()).get(groupId);
        // Para un grupo inexistente Kafka responde con estado DEAD en vez de un error.
        if (description == null || description.state() == ConsumerGroupState.DEAD) {
            throw new ResourceNotFoundException("El consumer group '" + groupId + "' no existe");
        }
        return description;
    }

    private static void add(Collection<AlterConfigOp> operations, String name, Object value) {
        if (value != null) {
            operations.add(new AlterConfigOp(new ConfigEntry(name, String.valueOf(value)), AlterConfigOp.OpType.SET));
        }
    }

    /** Espera la respuesta de Kafka y traduce sus errores a los de esta API. */
    private static <T> T await(KafkaFuture<T> future) {
        try {
            return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operación interrumpida", e);
        } catch (TimeoutException e) {
            throw new org.apache.kafka.common.errors.TimeoutException("Kafka no respondió a tiempo", e);
        } catch (ExecutionException e) {
            throw translate(e.getCause());
        }
    }

    static RuntimeException translate(Throwable cause) {
        if (cause instanceof TopicExistsException) {
            return new ResourceConflictException("El tópico ya existe");
        }
        if (cause instanceof UnknownTopicOrPartitionException) {
            return new ResourceNotFoundException("El tópico no existe");
        }
        if (cause instanceof GroupIdNotFoundException) {
            return new ResourceNotFoundException("El consumer group no existe");
        }
        if (cause instanceof GroupNotEmptyException) {
            return new ResourceConflictException("El grupo tiene consumidores activos");
        }
        if (cause instanceof InvalidReplicationFactorException || cause instanceof InvalidPartitionsException
                || cause instanceof InvalidConfigurationException) {
            return new InvalidOperationException(cause.getMessage());
        }
        return cause instanceof RuntimeException runtime ? runtime : new IllegalStateException(cause);
    }
}
