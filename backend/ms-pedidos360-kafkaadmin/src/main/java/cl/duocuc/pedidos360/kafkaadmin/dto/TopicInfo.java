package cl.duocuc.pedidos360.kafkaadmin.dto;

import java.util.List;
import java.util.Map;

public record TopicInfo(String name, int partitions, int replicationFactor, List<Partition> detail,
                        Map<String, String> config) {

    public record Partition(int partition, int leader, List<Integer> replicas, List<Integer> inSyncReplicas) {
    }
}
