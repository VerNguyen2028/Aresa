FROM node:24-bookworm-slim
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1 \
    NEXT_PUBLIC_DATA_SOURCE=api \
    NEXT_PUBLIC_IAM_LOGIN_PROVIDER=keycloak
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit
COPY frontend ./
RUN npm run build
CMD ["node", "node_modules/next/dist/bin/next", "start", "--hostname", "0.0.0.0", "--port", "3000"]
