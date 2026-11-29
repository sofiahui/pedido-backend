package cl.duocuc.pedidos360.kafkaadmin.dto;

import java.util.List;

public record GroupInfo(String groupId, String state, String assignor, List<Member> members,
                        long totalLag, List<PartitionOffset> offsets) {

    public record Member(String clientId, String host, List<String> partitions) {
    }

    /** lag = último offset escrito en la partición menos el offset confirmado por el grupo. */
    public record PartitionOffset(String topic, int partition, long committedOffset, long endOffset, long lag) {
    }
}
