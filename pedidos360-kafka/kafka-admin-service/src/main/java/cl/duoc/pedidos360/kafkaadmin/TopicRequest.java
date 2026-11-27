package cl.duoc.pedidos360.kafkaadmin;

import jakarta.validation.constraints.*;
import java.util.Map;

public record TopicRequest(@NotBlank String nombre, @Min(1) int particiones, @Min(1) @Max(3) short replicas,
                           Map<String, String> configs) {}
