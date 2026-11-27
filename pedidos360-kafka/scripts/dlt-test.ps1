# Envia un mensaje corrupto a pedidos.eventos -> debe terminar en pedidos.eventos.DLT
Write-Host "Enviando mensaje invalido a pedidos.eventos..." -ForegroundColor Yellow
'{"eventId":"malo-1","pedidoId":99,"total":-500}' | docker exec -i kafka1 kafka-console-producer --bootstrap-server kafka1:9092 --topic pedidos.eventos
Start-Sleep -Seconds 8
Write-Host "`nLog del consumidor (busca [DLT]):" -ForegroundColor Cyan
docker logs reporteria-service 2>&1 | Select-String "DLT"
Write-Host "`nContenido de pedidos.eventos.DLT:" -ForegroundColor Cyan
docker exec kafka1 kafka-console-consumer --bootstrap-server kafka1:9092 --topic pedidos.eventos.DLT --from-beginning --timeout-ms 8000
