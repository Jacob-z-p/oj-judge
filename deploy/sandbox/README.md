# Sandbox 运行时镜像

本目录构建判题用运行时镜像 `oj-judge/runtime:1.0`，内含：

- Linux `g++`（C++17）
- JDK 21
- Python 3
- Go 1.27
- 静态编译的 `/usr/local/bin/oj-runner`
- 预热后的只读 Go 构建缓存 `/opt/oj/go-cache`
- 非登录用户 `ojrun`（uid / gid 均为 10001）

沙箱**不会**在运行期拉取该镜像。镜像内容变化后应递增标签，并同步修改 `SANDBOX_RUNTIME_IMAGE` 默认值。

## 构建

在仓库根目录执行：

```text
docker build -t oj-judge/runtime:1.0 deploy/sandbox
```

也可以使用 Compose 的 build-only profile：

```text
docker compose --profile build-only build sandbox-runtime
```

构建成功后可用：

```text
docker run --rm oj-judge/runtime:1.0 g++ --version
docker run --rm oj-judge/runtime:1.0 java -version
docker run --rm oj-judge/runtime:1.0 python3 --version
docker run --rm oj-judge/runtime:1.0 go version
docker run --rm oj-judge/runtime:1.0 oj-runner
```

最后一条应因缺少参数以非 0 退出，说明运行器已安装。

## 镜像加速

国内网络直接访问 Docker Hub 可能失败。可先配置可用的 registry mirror，或从镜像站拉取后再打回官方标签，**不要改 Dockerfile 中的官方镜像名**：

```text
docker pull docker.m.daocloud.io/library/golang:1.27-trixie
docker tag docker.m.daocloud.io/library/golang:1.27-trixie golang:1.27-trixie

docker pull docker.m.daocloud.io/library/eclipse-temurin:21-jdk-noble
docker tag docker.m.daocloud.io/library/eclipse-temurin:21-jdk-noble eclipse-temurin:21-jdk-noble
```

然后再执行上面的 `docker build`。

## 运行约束

- 需要 Docker Engine 26+、Linux 容器、cgroup v2。
- 宿主机上的 MinGW `g++` 或 Windows Go **不能**替代本镜像内的工具链。
- 执行容器无网络、只读根文件系统；用户代码以 `ojrun` 运行。
