# Pedidos360 - Script de pruebas para generar evidencias (PowerShell)
# Ejecutar desde la carpeta del proyecto:  powershell -ExecutionPolicy Bypass -File scripts\demo.ps1
$ErrorActionPreference = "Continue"
function Titulo($t) { Write-Host "`n==================== $t ====================" -ForegroundColor Cyan }

Titulo "1. Estado de contenedores"
docker compose ps

Titulo "2. Topicos (3 particiones, 3 replicas)"
docker exec kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic pedidos.eventos
docker exec kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic pedidos.auditoria

Titulo "3. Crear 5 pedidos (POST /api/pedidos)"
$productos = @(@("Notebook",1,549990),@("Mouse",2,12990),@("Monitor",1,189990),@("Teclado",3,24990),@("Audifonos",1,39990))
$i = 1
foreach ($p in $productos) {
  $body = @{ clienteEmail="cliente$i@pedidos360.cl"; producto=$p[0]; cantidad=$p[1]; precioUnitario=$p[2] } | ConvertTo-Json
  $r = Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/pedidos -ContentType "application/json" -Body $body
  Write-Host ("Pedido {0} creado - total {1} - eventId {2}" -f $r.pedido.id, $r.pedido.total, $r.eventId)
  $i++
}

Titulo "4. Cambios de estado (PATCH)"
Invoke-RestMethod -Method Patch -Uri "http://localhost:8081/api/pedidos/1/estado?estado=PAGADO" | Out-Null
Invoke-RestMethod -Method Patch -Uri "http://localhost:8081/api/pedidos/1/estado?estado=DESPACHADO" | Out-Null
Invoke-RestMethod -Method Patch -Uri "http://localhost:8081/api/pedidos/2/estado?estado=CANCELADO" | Out-Null
Start-Sleep -Seconds 3

Titulo "5. Metricas de reporteria (GET /api/reportes/metricas)"
Invoke-RestMethod http://localhost:8082/api/reportes/metricas | ConvertTo-Json -Depth 5

Titulo "6. Auditoria del pedido 1 (GET /api/auditoria/eventos?pedidoId=1)"
Invoke-RestMethod "http://localhost:8083/api/auditoria/eventos?pedidoId=1" | ConvertTo-Json -Depth 5

Titulo "7. Consumer groups y offsets"
docker exec kafka1 kafka-consumer-groups --bootstrap-server kafka1:9092 --describe --group pedidos-reporteria
docker exec kafka1 kafka-consumer-groups --bootstrap-server kafka1:9092 --describe --group pedidos-auditoria
