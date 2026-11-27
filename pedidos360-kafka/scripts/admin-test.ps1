# CRUD de topicos con el microservicio kafka-admin-service (puerto 8084)
function Titulo($t) { Write-Host "`n==================== $t ====================" -ForegroundColor Cyan }
Titulo "Crear topico pedidos.notificaciones (3 particiones, 3 replicas)"
$body = @{ nombre="pedidos.notificaciones"; particiones=3; replicas=3; configs=@{ "min.insync.replicas"="2" } } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8084/api/admin/topics -ContentType "application/json" -Body $body | ConvertTo-Json -Depth 5
Titulo "Modificar configuracion retention.ms = 1 dia"
Invoke-RestMethod -Method Put -Uri http://localhost:8084/api/admin/topics/pedidos.notificaciones/configs -ContentType "application/json" -Body '{"retention.ms":"86400000"}' | ConvertTo-Json -Depth 5
Titulo "Aumentar a 4 particiones"
Invoke-RestMethod -Method Put -Uri "http://localhost:8084/api/admin/topics/pedidos.notificaciones/particiones?total=4" | ConvertTo-Json -Depth 5
Titulo "Listar topicos"
Invoke-RestMethod http://localhost:8084/api/admin/topics
Titulo "Eliminar topico"
Invoke-WebRequest -Method Delete -Uri http://localhost:8084/api/admin/topics/pedidos.notificaciones -UseBasicParsing | Select-Object StatusCode
Invoke-RestMethod http://localhost:8084/api/admin/topics
