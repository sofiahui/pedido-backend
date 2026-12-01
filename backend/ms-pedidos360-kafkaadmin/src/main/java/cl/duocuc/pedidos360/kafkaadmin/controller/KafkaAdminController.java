package cl.duocuc.pedidos360.kafkaadmin.controller;

import cl.duocuc.pedidos360.kafkaadmin.dto.ClusterInfo;
import cl.duocuc.pedidos360.kafkaadmin.dto.CreateTopicRequest;
import cl.duocuc.pedidos360.kafkaadmin.dto.GroupInfo;
import cl.duocuc.pedidos360.kafkaadmin.dto.GroupSummary;
import cl.duocuc.pedidos360.kafkaadmin.dto.Names;
import cl.duocuc.pedidos360.kafkaadmin.dto.PartitionsRequest;
import cl.duocuc.pedidos360.kafkaadmin.dto.ResetOffsetsRequest;
import cl.duocuc.pedidos360.kafkaadmin.dto.TopicInfo;
import cl.duocuc.pedidos360.kafkaadmin.dto.UpdateTopicConfigRequest;
import cl.duocuc.pedidos360.kafkaadmin.service.KafkaAdminService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/kafka")
@PreAuthorize("hasRole('ADMIN')")
public class KafkaAdminController {

    private final KafkaAdminService service;

    public KafkaAdminController(KafkaAdminService service) {
        this.service = service;
    }

    @GetMapping("/cluster")
    @Operation(summary = "Brokers y controlador del clúster")
    public ClusterInfo cluster() {
        return service.cluster();
    }

    @GetMapping("/topics")
    @Operation(summary = "Lista los tópicos")
    public List<String> topics() {
        return service.listTopics();
    }

    @GetMapping("/topics/{name}")
    @Operation(summary = "Particiones, líderes, réplicas, ISR y configuración de un tópico")
    public TopicInfo topic(@PathVariable @Pattern(regexp = Names.TOPIC, message = Names.TOPIC_MESSAGE) String name) {
        return service.describeTopic(name);
    }

    @PostMapping("/topics")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crea un tópico")
    public TopicInfo create(@Valid @RequestBody CreateTopicRequest request) {
        return service.createTopic(request);
    }

    @PatchMapping("/topics/{name}/config")
    @Operation(summary = "Modifica retención, cleanup policy o min.insync.replicas")
    public TopicInfo updateConfig(
            @PathVariable @Pattern(regexp = Names.TOPIC, message = Names.TOPIC_MESSAGE) String name,
            @Valid @RequestBody UpdateTopicConfigRequest request) {
        return service.updateConfig(name, request);
    }

    @PatchMapping("/topics/{name}/partitions")
    @Operation(summary = "Aumenta el número de particiones")
    public TopicInfo addPartitions(
            @PathVariable @Pattern(regexp = Names.TOPIC, message = Names.TOPIC_MESSAGE) String name,
            @Valid @RequestBody PartitionsRequest request) {
        return service.addPartitions(name, request.partitions());
    }

    @DeleteMapping("/topics/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Elimina un tópico (los del sistema están protegidos)")
    public void delete(@PathVariable @Pattern(regexp = Names.TOPIC, message = Names.TOPIC_MESSAGE) String name) {
        service.deleteTopic(name);
    }

    @GetMapping("/groups")
    @Operation(summary = "Lista los consumer groups y su estado")
    public List<GroupSummary> groups() {
        return service.listGroups();
    }

    @GetMapping("/groups/{groupId}")
    @Operation(summary = "Miembros, particiones asignadas, offsets y lag de un grupo")
    public GroupInfo group(@PathVariable String groupId) {
        return service.describeGroup(groupId);
    }

    @PostMapping("/groups/{groupId}/reset")
    @Operation(summary = "Mueve los offsets de un grupo detenido (earliest o latest)")
    public GroupInfo reset(@PathVariable String groupId, @Valid @RequestBody ResetOffsetsRequest request) {
        return service.resetOffsets(groupId, request);
    }

    @DeleteMapping("/groups/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Elimina un consumer group sin miembros activos")
    public void deleteGroup(@PathVariable String groupId) {
        service.deleteGroup(groupId);
    }
}
