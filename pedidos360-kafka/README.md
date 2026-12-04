# Pedidos360 · DSY1107 Evaluación Final Transversal

Gestión de pedidos con Angular 18, microservicios Spring Boot (Java 17), RabbitMQ, Apache Kafka y PostgreSQL,
con login Auth0 (OAuth 2.0 / OpenID Connect) y despliegue en AWS (EC2 + API Gateway).

## Arquitectura
Navegador → API Gateway (autorizador JWT de Auth0) → EC2 con Docker Compose.
El frontend usa código de autorización con PKCE y los backends vuelven a validar el JWT (emisor y audiencia).

| Servicio | Puerto | Rol |
|---|---|---|
| frontend | 4200 | Angular servido por nginx |
| pedidos-service | 8081 | CRUD `/api/pedidos` (PostgreSQL); productor Kafka y RabbitMQ |
| reporteria-service | 8082 | Consumidor Kafka: `/api/reportes/metricas` |
| auditoria-service | 8083 | Consumidor Kafka: `/api/auditoria/eventos` |
| kafka-admin-service | 8084 | `/api/admin/topics` |
| notificaciones-service | 8085 | Consumidores RabbitMQ y registro de la DLQ |
| rabbit-admin-service | 8086 | `/api/rabbit/colas`, `/exchanges`, `/bindings` |
| kafka-ui | 8080 | Administración visual de Kafka |
| rabbitmq1 / rabbitmq2 | 15672 / 15673 | Cluster de 2 nodos |
| kafka1-3 / zookeeper1-3 | 29092-29094 | 3 brokers y 3 Zookeeper |

## Ejecutar en local
```bash
cp .env.example .env
docker compose up -d --build
```
Aplicación: http://localhost:4200

## Desplegar en AWS
En AWS CloudShell, con la IP pública propia (para restringir los paneles de administración):
```bash
curl -fsSL https://raw.githubusercontent.com/ELNACHITO/pedidos360-kafka/examen-final/pedidos360-kafka/deploy/aws.sh -o aws.sh
bash aws.sh TU_IP
```
Luego se agrega la URL del API Gateway en Auth0 (Callback URL, Logout URL y Web Origin).
El script tiene fijos el tenant, el Client ID (público) y la audiencia de Auth0.

## RabbitMQ
| Exchange | Tipo | Uso |
|---|---|---|
| pedidos.direct | direct | facturación (pedido creado) y despacho (pedido pagado) |
| pedidos.topic | topic | notificaciones, clave `pedido.<estado>` |
| pedidos.dlx | direct | mensajes fallidos |

Colas `pedidos.facturacion.q`, `pedidos.despacho.q`, `pedidos.notificaciones.q`, cada una con su `.dlq`.
Un correo de cliente que empieza con `error` simula una falla: tras 3 intentos el mensaje va a la DLQ y se registra con `[DLQ]`.

## Kafka
| Tópico | Particiones | Réplicas |
|---|---|---|
| pedidos.eventos | 3 | 3 |
| pedidos.auditoria | 3 | 3 |
| pedidos.eventos.DLT / pedidos.auditoria.DLT | 3 | 3 |

Key = pedidoId (orden por pedido), `acks=all` con idempotencia y `min.insync.replicas=2`.

## Limitaciones
- PostgreSQL corre como contenedor dentro de la instancia (no es un servicio administrado).
- Las colas RabbitMQ son clásicas: hay cluster, pero no se replican entre nodos.
- Las credenciales incluidas son solo de prueba.
- Los scripts de `scripts/` no envían token: usarlos en local con `AUTH_ENABLED=false`.
