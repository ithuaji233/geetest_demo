SDK 目录下有 `.framework` 与 `.xcframework` 两个格式的 SDK，其中 `.framework` 为传统的 fat-binary 格式。

2019 年随着 M1 芯片的推出，arm64 架构存在真机和模拟器两种架构，而传统的 fat-binary 无法适配。为了解决这个问题，苹果推出了 `.xcframework`。

考虑到 `.xcframework` 需要 Xcode11 支持，且部分用户集成环境复杂，并不一定都支持，所以我们暂时还提供两种格式的 SDK。

未来，我们也将仅提供 `.xcframework`格式的 SDK，请尽快升级。
