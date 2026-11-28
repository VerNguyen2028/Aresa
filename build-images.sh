#!/usr/bin/env bash
# Chạy tại thư mục services/ của Aresa-hieu (đặt 2 thư mục gov-service, med-service cùng cấp script này).
set -euo pipefail
for s in gov-service med-service; do
  docker buildx build --platform linux/arm64 -t "aresa/${s}:latest" --load "./${s}"
  docker save "aresa/${s}:latest" | gzip > "${s}-arm64.tar.gz"   # file để chuyển sang máy ARM64
done
docker image ls --format 'table {{.Repository}}\t{{.Tag}}\t{{.Size}}' | grep aresa/
