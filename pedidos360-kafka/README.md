# Pedidos360 · Evaluación 3 · Apache Kafka

Integración de streaming de eventos en Pedidos360 con **Apache Kafka**: 3 nodos Zookeeper, 3 brokers,
Kafka-UI y 4 microservicios Spring Boot (Java 17).

| Servicio | Puerto | Rol |
|---|---|---|
| pedidos-service | 8081 | **Productor**: `POST /api/pedidos`, `PATCH /api/pedidos/{id}/estado` |
| reporteria-service | 8082 | **Consumidor** (grupo `pedidos-reporteria`): `GET /api/reportes/metricas` |
| auditoria-service | 8083 | **Consumidor** (grupo `pedidos-auditoria`): `GET /api/auditoria/eventos` |
| kafka-admin-service | 8084 | **Administrador**: crear / modificar / eliminar tópicos y configs |
| kafka-ui | 8080 | Administración visual de brokers y tópicos |
| kafka1/2/3 | 29092-29094 | Brokers (RF=3, min.insync.replicas=2) |
| zookeeper1/2/3 | — | Ensemble de coordinación (quórum 2 de 3) |

## Levantar
```bash
docker compose up -d --build
docker compose ps
```
Kafka-UI: http://localhost:8080

## Tópicos
| Tópico | Particiones | Réplicas | Uso |
|---|---|---|---|
| pedidos.eventos | 3 | 3 | Reportería |
| pedidos.auditoria | 3 | 3 | Auditoría |
| pedidos.eventos.DLT / pedidos.auditoria.DLT | 3 | 3 | Mensajes fallidos (Dead Letter) |

## Pruebas (generan las evidencias)
```powershell
powershell -ExecutionPolicy Bypass -File scripts\demo.ps1
powershell -ExecutionPolicy Bypass -File scripts\dlt-test.ps1
powershell -ExecutionPolicy Bypass -File scripts\failover-test.ps1
powershell -ExecutionPolicy Bypass -File scripts\admin-test.ps1
```

## Decisiones de diseño
- **Key = pedidoId**: todos los eventos de un pedido van a la misma partición → orden garantizado por pedido.
- **acks=all + idempotencia**: el productor no pierde ni duplica eventos ante reintentos.
- **RF=3 + min.insync.replicas=2**: tolera la caída de 1 broker sin perder escrituras.
- **Consumer groups separados**: reportería y auditoría leen el mismo hecho con offsets independientes.
- **DLT**: 3 reintentos y luego el mensaje se desvía a `<topic>.DLT`, registrado en log.
- **Auto creación de tópicos deshabilitada**: los tópicos se crean de forma controlada (kafka-init / admin).
- **Kafka complementa a RabbitMQ**: RabbitMQ sigue para mensajería punto a punto (notificaciones);
  Kafka agrega el log de eventos persistente y re-leíble para analítica y auditoría.
