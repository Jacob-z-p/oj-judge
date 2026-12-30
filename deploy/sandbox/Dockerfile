# 运行时镜像 oj-judge/runtime:1.0：JDK 21、g++、Python 3、Go 与 oj-runner。
# 作者：jacobzp
FROM eclipse-temurin:21-jdk-noble AS jdk

FROM golang:1.27-trixie

RUN apt-get update \
    && apt-get install -y --no-install-recommends g++ python3 gcc libc6-dev \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -g 10001 ojrun \
    && useradd -u 10001 -g 10001 -M -s /usr/sbin/nologin ojrun

COPY --from=jdk /opt/java/openjdk /opt/java/openjdk
ENV JAVA_HOME=/opt/java/openjdk \
    PATH=/opt/java/openjdk/bin:/usr/local/go/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin \
    LANG=C.UTF-8 \
    GOTOOLCHAIN=local

COPY runner/oj-runner.c /tmp/oj-runner.c
RUN gcc -O2 -static -o /usr/local/bin/oj-runner /tmp/oj-runner.c \
    && rm -f /tmp/oj-runner.c \
    && chmod 755 /usr/local/bin/oj-runner

COPY go-warmup/main.go /tmp/go-warmup/main.go
RUN mkdir -p /opt/oj/go-cache /tmp/gopath \
    && cd /tmp/go-warmup \
    && GO111MODULE=off CGO_ENABLED=0 GOPROXY=off GOTOOLCHAIN=local \
       GOCACHE=/opt/oj/go-cache GOPATH=/tmp/gopath GOTMPDIR=/tmp HOME=/tmp \
       go build -o /tmp/oj-go-warmup main.go \
    && chown -R root:root /opt/oj/go-cache \
    && chmod -R a+rX,go-w /opt/oj/go-cache \
    && rm -rf /tmp/go-warmup /tmp/gopath /tmp/oj-go-warmup

# 去除镜像内所有 setuid / setgid 位
RUN find / -xdev -perm /6000 -type f -exec chmod a-s {} +
