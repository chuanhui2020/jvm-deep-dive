# Windows 本机辅助工具

项目的主要实验入口是 [Minikube Pod](../docs/PODS.md)。此目录的 PowerShell 用于源码开发、快速本机复现和脚本回归，不负责创建 Minikube 或 Linux cgroup 限制；正常学习不要求运行它们。

| 文件 | 本机用途 |
| --- | --- |
| run-lab.ps1 | 构建并运行指定实验，显式传递 JVM/应用参数 |
| run-gc-fault.ps1 | 运行受超时限制的故障/修复对照，保存本机日志与 dump |
| verify-labs.ps1 | 22 个打包入口的语义与有界负载检查 |
| verify-gc-evidence.ps1 | 检查状态标记误报、跨轮转文件去重、缺失日志、路径、环境和超时处理 |
| jdk.ps1 / gc-evidence.ps1 | 内部辅助函数，无需直接执行 |
| labs.json / gc-faults.json | 本机启动和回归参数；Pod 参数以各项目 Job 和镜像为准 |

使用这些工具才需要宿主机完整 JDK 25。PowerShell 参数不会自动修改 Pod；比较 CPU 配额或 OOMKilled 必须运行相应 Kubernetes 清单。Linux/macOS 本机开发可直接使用各项目 Maven Wrapper 和 java。

```powershell
./mvnw.cmd verify
./scripts/verify-labs.ps1
./scripts/verify-gc-evidence.ps1
```

`verify-labs.ps1` 会自动创建 `build/` 保存检查日志，新克隆无需先运行其他脚本。缓存保留场景会执行超过容量的分配，并校验最终 payload 为 8 MiB。

### 读取一次本机故障摘要

完成 Maven 构建后，可用 8 MiB 直接内存的小负载熟悉输出。

```powershell
./scripts/run-gc-fault.ps1 -Lab container-budget -Mode fixed -LabArgs @('8') -SkipBuild
```

在脚本打印的证据目录中打开 `result.json`。本例正常结束时，`exitCode` 为 0，`workloadCompleted` 为 `true`，`caughtOom` 为 `false`。后两个字段来自 stdout 中的完整标记行。复核事件计数时，查看该目录中保留的 `jvm.log` 和轮转文件。`gcLogEvidenceAvailable=false` 时计数为 `null`。[字段和证据文件说明](../docs/gc-failures/README.md#3-本机辅助取证可选)
