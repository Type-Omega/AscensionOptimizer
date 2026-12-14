<p align="center">
  <img src="docs/assets/logo.png" width="420" alt="Ascension Optimizer logo" />
</p>

# Ascension Optimizer

[English](README.md) · [Português](README.pt-BR.md) · **中文**

为大型整合包打造的实测性能优化模组，专为 [Type Omega](https://github.com/Type-Omega) 编写，但也可用于任何 Forge 1.20.1 整合包（不依赖其他模组）。

每项优化都是独立功能，可在 `config/ascopt-mixins.properties` 中关闭；若目标模组缺失，对应功能会自动跳过。每项功能都必须附带使用整合包 `tools/perf_bench.py` 测得的前后对比数据（专用服务器，完整整合包，3 次启动的中位数）。

## 功能

| 功能 | 作用 | 实测收益（Type Omega，129 个模组） |
| --- | --- | --- |
| `gtcovers`（需要 GTCEu） | GTCEu 的 `getCovers()` 每次调用都会构建 stream 和 list，而机器与附属每 tick 都会调用；改用普通循环替代 | 2,000 台运行中的 LV 电炉（搭配 GTNA 0.6.0）：每 tick 3.93 ms，原为 8.37 ms（−53%） |
| `gtstreams`（需要 GTCEu） | `SteamBoilerMachine` 在订阅更新及 `autoOutput()` 每 5 tick 时会构建 `Direction.stream()` 流水线；改用遍历静态 `Direction[]` 的普通循环替代 | 500 台运行中的低压蒸汽固体锅炉（7 次交错测试，1,200 tick，4 GB 堆内存）：每 tick 1.052 ms，原为 1.136 ms（−7.4%）；最差 tick 8.720 ms，原为 11.635 ms |
| `gtpreviews`（客户端；需要 GTCEu、LDLib、EMI） | EMI 原先在重载时会构建所有多方块结构预览和每页 GTCEu 配方，仅为了读取槽位；现在仅在打开页面时构建，并直接按页面自身规则从结构和配方中读取槽位 | Type Omega 客户端（141 个模组，4 GB 堆内存，对比 0.2.3 进行 7 vs 5 次测试）：EMI 重载 17.2 s，原为 22.7 s（−24%）；进入世界到 EMI 就绪 15.2 s，原为 20.7 s（−27%） |
| `gtfluidlookup`（需要 GTCEu） | `ChemicalHelper#getMaterial(Fluid)` 在不存在流体标签时仍会在每次调用时扫描所有材料并最终返回空；现在直接返回 | 专用服务器（5 组交错测试，4 GB 堆内存）：启动 44.2 s，原为 46.2 s（−4%） |
| `spawnchunks` | 将常加载出生点区块从 21×21 = 441 个缩小为 5×5 = 25 个（`config/ascopt-common.toml` 中的 `spawnChunkRadius`，范围 2–11；原版为 11） | 服务器就绪耗时 31 s，原为 47 s（−34%）；世界准备耗时 5.9 s，原为 21.0 s（−72%）；Full GC 后存活堆内存 625 MB，原为 887 MB（−30%） |

出生点区块会一直保持加载，因此更小的范围也意味着更少区块持续进行 tick。原本依赖原版出生点区块的农场需要使用区块加载器替代。

## 构建

```sh
./gradlew build
```

## 许可证

[LGPL-3.0](LICENSE.MD)。从零编写。
