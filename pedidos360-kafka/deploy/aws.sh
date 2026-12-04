#!/bin/bash
# Despliega Pedidos360 en AWS (EC2 + API Gateway con authorizer JWT de Auth0).
# Uso en la terminal del Learner Lab:  bash aws.sh TU_IP_PUBLICA
set -euo pipefail
export AWS_DEFAULT_REGION=us-east-1 AWS_PAGER=""
MI_IP="${1:?Falta tu IP publica (https://checkip.amazonaws.com)}"
ISSUER="https://dev-cdussc18rrg10nso.us.auth0.com/"
AUDIENCE="https://pedidos360-api"
CLIENT_ID="dVanIum8CmQVbTbnDauXQyoMxI5EcP6m"

EXISTE=$(aws apigatewayv2 get-apis --query "Items[?Name=='pedidos360'].ApiEndpoint" --output text)
if [ -n "$EXISTE" ]; then echo "Ya existe: $EXISTE (no se crea de nuevo)"; exit 0; fi

echo "1/5 API Gateway"
read -r API URL <<<"$(aws apigatewayv2 create-api --name pedidos360 --protocol-type HTTP --query '[ApiId,ApiEndpoint]' --output text)"

echo "2/5 Red e IP fija"
VPC=$(aws ec2 describe-vpcs --filters Name=isDefault,Values=true --query 'Vpcs[0].VpcId' --output text)
SG=$(aws ec2 create-security-group --group-name pedidos360-sg --description pedidos360 --vpc-id "$VPC" --query GroupId --output text)
for P in 4200 8081 8082 8083 8084 8086; do
  aws ec2 authorize-security-group-ingress --group-id "$SG" --protocol tcp --port $P --cidr 0.0.0.0/0 >/dev/null
done
for P in 8080 15672 15673; do
  aws ec2 authorize-security-group-ingress --group-id "$SG" --protocol tcp --port $P --cidr "$MI_IP/32" >/dev/null
done
read -r ALLOC IP <<<"$(aws ec2 allocate-address --domain vpc --query '[AllocationId,PublicIp]' --output text)"

echo "3/5 Servidor EC2 (t3.large)"
cat > /tmp/userdata.sh <<UD
#!/bin/bash
set -x
dd if=/dev/zero of=/swap bs=1M count=4096 && chmod 600 /swap && mkswap /swap && swapon /swap
echo '/swap none swap sw 0 0' >> /etc/fstab
dnf install -y docker git
systemctl enable --now docker
mkdir -p /usr/local/lib/docker/cli-plugins
curl -fsSL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64 -o /usr/local/lib/docker/cli-plugins/docker-compose
curl -fsSL https://github.com/docker/buildx/releases/download/v0.19.3/buildx-v0.19.3.linux-amd64 -o /usr/local/lib/docker/cli-plugins/docker-buildx
chmod +x /usr/local/lib/docker/cli-plugins/*
git clone -b examen-final https://github.com/ELNACHITO/pedidos360-kafka /opt/repo
cd /opt/repo/pedidos360-kafka
cat > .env <<ENV
AUTH_ENABLED=true
AUTH_ISSUER=$ISSUER
AUTH_AUDIENCE=$AUDIENCE
ALLOWED_ORIGIN=$URL
ENV
cat > frontend/public/config.json <<CFG
{"issuer":"$ISSUER","clientId":"$CLIENT_ID","audience":"$AUDIENCE","pedidosUrl":"$URL","reporteriaUrl":"$URL","auditoriaUrl":"$URL"}
CFG
docker compose up -d --build || docker compose up -d --build
UD
AMI=$(aws ssm get-parameter --name /aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64 --query Parameter.Value --output text)
ID=$(aws ec2 run-instances --image-id "$AMI" --instance-type t3.large --security-group-ids "$SG" \
  --iam-instance-profile Name=LabInstanceProfile --user-data file:///tmp/userdata.sh \
  --block-device-mappings 'DeviceName=/dev/xvda,Ebs={VolumeSize=30,VolumeType=gp3}' \
  --tag-specifications 'ResourceType=instance,Tags=[{Key=Name,Value=pedidos360}]' \
  --query 'Instances[0].InstanceId' --output text)
aws ec2 wait instance-running --instance-ids "$ID"
aws ec2 associate-address --instance-id "$ID" --allocation-id "$ALLOC" >/dev/null

echo "4/5 Autorizador JWT"
AUTH=$(aws apigatewayv2 create-authorizer --api-id "$API" --name auth0 --authorizer-type JWT \
  --identity-source '$request.header.Authorization' \
  --jwt-configuration "Audience=$AUDIENCE,Issuer=$ISSUER" --query AuthorizerId --output text)

echo "5/5 Rutas"
integrar() { aws apigatewayv2 create-integration --api-id "$API" --integration-type HTTP_PROXY \
  --integration-method ANY --payload-format-version 1.0 --integration-uri "$1" --query IntegrationId --output text; }
protegida() { aws apigatewayv2 create-route --api-id "$API" --route-key "$1" --target "integrations/$(integrar "$2")" \
  --authorization-type JWT --authorizer-id "$AUTH" >/dev/null; echo "  $1 (JWT)"; }
publica() { aws apigatewayv2 create-route --api-id "$API" --route-key "$1" --target "integrations/$(integrar "$2")" >/dev/null; }
for R in pedidos:8081 admin/topics:8084; do
  P=${R%:*}; PORT=${R#*:}
  protegida "ANY /api/$P" "http://$IP:$PORT/api/$P"
  protegida "ANY /api/$P/{proxy+}" "http://$IP:$PORT/api/$P/{proxy}"
done
for R in reportes:8082 auditoria:8083 rabbit:8086; do
  P=${R%:*}; PORT=${R#*:}
  protegida "ANY /api/$P/{proxy+}" "http://$IP:$PORT/api/$P/{proxy}"
done
publica "GET /" "http://$IP:4200/"
publica "GET /{proxy+}" "http://$IP:4200/{proxy}"
aws apigatewayv2 create-stage --api-id "$API" --stage-name '$default' --auto-deploy >/dev/null

echo
echo "LISTO. Copia estas lineas:"
echo "URL=$URL"
echo "IP=$IP"
echo "La aplicacion demora unos 10-15 minutos en quedar arriba."
