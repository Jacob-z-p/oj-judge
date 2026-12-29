# Sandbox runtime

运行时镜像占位目录。P0 可保持为空，不构建 `oj-judge/runtime`，也不挂载 Docker Socket。

P2 起在此提供预构建工具镜像 Dockerfile（JDK 21、g++、Python 3、Go）。
