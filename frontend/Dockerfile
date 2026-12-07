# syntax=docker/dockerfile:1.7
FROM --platform=$BUILDPLATFORM node:22-slim AS build
WORKDIR /app

ENV NEXT_TELEMETRY_DISABLED=1

COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund

COPY . .

ARG NEXT_PUBLIC_DATA_SOURCE=api
ARG NEXT_PUBLIC_API_BASE_URL=https://aresa.tech
ENV NEXT_PUBLIC_DATA_SOURCE=${NEXT_PUBLIC_DATA_SOURCE} \
    NEXT_PUBLIC_API_BASE_URL=${NEXT_PUBLIC_API_BASE_URL} \
    NODE_OPTIONS="--max-old-space-size=1024"

RUN npm run build

FROM --platform=$BUILDPLATFORM node:22-slim AS target-deps
WORKDIR /app

ARG TARGETARCH
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm \
    NPM_CPU=$([ "$TARGETARCH" = "arm64" ] && echo "arm64" || echo "x64") && \
    npm ci --omit=dev --os=linux --cpu="$NPM_CPU" --libc=glibc --ignore-scripts --no-audit --no-fund && \
    test -d "node_modules/@next/swc-linux-${NPM_CPU}-gnu"

FROM node:22-slim AS runtime
WORKDIR /app

ENV NEXT_TELEMETRY_DISABLED=1

COPY --from=target-deps /app/node_modules ./node_modules
COPY --from=build /app/package.json ./package.json
COPY --from=build /app/next.config.ts ./next.config.ts
COPY --from=build /app/public ./public
COPY --from=build /app/.next-web ./.next-web

ARG NODE_ENV=production
ARG PORT=3000
ARG HOSTNAME=0.0.0.0
ARG GOOGLE_CLIENT_ID=
ARG ORG_API_URL=http://org-service:8082
ARG REC_API_URL=http://rec-service:8083
ARG JOB_SEARCH_API_URL=http://job-search-service:8080
ARG IAM_API_URL=http://iam-service:8081
ARG IAM_AUTH_MODE=oidc
ARG IAM_AUTH_COOKIE_NAME=APP_SESSION

ENV NODE_ENV=${NODE_ENV} \
    PORT=${PORT} \
    HOSTNAME=${HOSTNAME} \
    GOOGLE_CLIENT_ID=${GOOGLE_CLIENT_ID} \
    ORG_API_URL=${ORG_API_URL} \
    REC_API_URL=${REC_API_URL} \
    JOB_SEARCH_API_URL=${JOB_SEARCH_API_URL} \
    IAM_API_URL=${IAM_API_URL} \
    IAM_AUTH_MODE=${IAM_AUTH_MODE} \
    IAM_AUTH_COOKIE_NAME=${IAM_AUTH_COOKIE_NAME}

EXPOSE 3000
CMD ["node", "node_modules/next/dist/bin/next", "start", "--hostname", "0.0.0.0", "--port", "3000"]
