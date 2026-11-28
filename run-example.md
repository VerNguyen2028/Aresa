# Chạy thử (ARM64)

```bash
docker run -d --name gov -p 8085:8085 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://<db-host>:5432/govdb \
  -e POSTGRES_USERNAME=... -e POSTGRES_PASSWORD=... \
  -e IAM_SERVICE_URL=http://<iam-host>:8087 aresa/gov-service:latest

docker run -d --name med -p 8086:8086 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://<db-host>:5432/meddb \
  -e POSTGRES_USERNAME=... -e POSTGRES_PASSWORD=... aresa/med-service:latest
```

Nối với frontend aresa-vinh: file `src/app/api/services/[service]/[...path]/route.ts`
hiện chỉ có org/rec/search. Thêm hai dòng vào `bases()`:
  gov: process.env.GOV_API_URL || "http://127.0.0.1:8085",
  med: process.env.MED_API_URL || "http://127.0.0.1:8086",
và đặt GOV_API_URL, MED_API_URL trong .env.local (server-only, giống ORG_API_URL).
