# Builder
FROM golang:1.21-bookworm AS builder

WORKDIR /data
COPY docker/config/img-builder/minio-image-to-webp .

RUN go env -w GOPROXY=https://goproxy.cn,direct && \
    CGO_ENABLED=1 GOOS=linux GOARCH=amd64 go build -ldflags "-s -w"

# Runner
FROM amd64/debian:bookworm AS runner
WORKDIR /data
COPY --from=builder /data/minio-image-to-webp ./minio-image-to-webp
ENTRYPOINT ["/data/minio-image-to-webp"]
