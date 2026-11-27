# Prueba de tolerancia a fallos: se detiene kafka2 y el sistema sigue operando (RF=3, min.insync=2)
function Titulo($t) { Write-Host "`n==================== $t ====================" -ForegroundColor Cyan }
Titulo "ANTES: lideres e ISR"
docker exec kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic pedidos.eventos
Titulo "Deteniendo broker kafka2"
docker stop kafka2
Start-Sleep -Seconds 15
Titulo "DESPUES: nuevo lider elegido, ISR sin el broker 2"
docker exec kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic pedidos.eventos
Titulo "Creando pedido con un broker caido"
$body = @{ clienteEmail="failover@pedidos360.cl"; producto="Prueba failover"; cantidad=1; precioUnitario=10000 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/pedidos -ContentType "application/json" -Body $body | ConvertTo-Json -Depth 4
Start-Sleep -Seconds 3
Invoke-RestMethod http://localhost:8082/api/reportes/metricas | ConvertTo-Json -Depth 5
Titulo "Recuperando kafka2"
docker start kafka2
Start-Sleep -Seconds 20
docker exec kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic pedidos.eventos
