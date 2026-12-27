# syntax=docker/dockerfile:1.7
# Plasma Browser from built programs: no compiler, no download. ghcr.io/context-dot-dev/plasma-browser
#
#   docker buildx build -f packaging/docker/Dockerfile --build-context programs=DIR --platform linux/amd64,linux/arm64 .
#
# DIR holds amd64/plasma-browser and arm64/plasma-browser (packaging/docker/build.sh lays it out). Then:
#   docker run --rm IMAGE html example.com                    any command
#   docker run --rm --init -p 127.0.0.1:9222:9222 -e PLASMA_BROWSER_TOKEN=secret IMAGE        CDP and WebDriver
#   docker run --rm --init -p 127.0.0.1:9222:9222 -e PLASMA_BROWSER_TOKEN=secret IMAGE api    the HTTP API
FROM debian:12-slim
ARG TARGETARCH
# More scripts than these: --build-arg FONTS="fonts-noto-cjk fonts-noto-core"
ARG FONTS=""
RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates fonts-dejavu-core fonts-liberation fonts-noto-color-emoji tini $FONTS \
    && rm -rf /var/lib/apt/lists/* /var/cache/debconf/*-old /var/log/*
COPY --from=programs --chmod=755 ${TARGETARCH}/plasma-browser /usr/local/bin/plasma-browser
COPY LICENSE THIRD-PARTY.md UNICODE-LICENSE.txt pkg/fonts/OFL.txt pkg/avif/NOTICE packaging/plasma-notices.md /usr/share/doc/plasma-browser/
COPY --chmod=755 packaging/docker-entrypoint.sh /usr/local/bin/
# The program must start on this image, or the build fails here rather than at the user's.
RUN plasma-browser version
USER 65534:65534
ENV HOME=/tmp
EXPOSE 9222
HEALTHCHECK --interval=15s --timeout=3s --start-period=5s CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/9222"]
LABEL org.opencontainers.image.source="https://github.com/context-dot-dev/plasma-browser" \
      org.opencontainers.image.url="https://bloodbrowser.context.dev" \
      org.opencontainers.image.title="Plasma Browser" \
      org.opencontainers.image.description="A headless browser in one file: CDP, WebDriver, an HTTP API, MCP and a command line" \
      org.opencontainers.image.licenses="MIT"
# tini forwards signals and reaps children, so `docker run --rm IMAGE html URL` stops on Ctrl-C without --init
# (-s: no warning when --init puts another init in front of it).
ENTRYPOINT ["tini", "-s", "--", "docker-entrypoint.sh"]
