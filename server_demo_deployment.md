# Server Demo 部署说明

## 当前部署（2026-10-12）

- 服务器：`106.14.181.81`，SSH `22`，运行用户 `admin2`。
- 维护前先读取服务器 `/root/server_demo_部署说明.md`。
- 代码及工作目录：`/home/admin2/server_demo`，入口 `app.py`，人脸模块 `face_api.py`。
- admin2 的 PM2 进程 `server_demo`，fork 模式，解释器 `python3`；保存文件 `/home/admin2/.pm2/dump.pm2`。
- 监听 `0.0.0.0:28591`；公网 `http://106.14.181.81:28591`。
- 本服务无 Nginx 代理或站点配置。服务器存在 `/etc/nginx`，本轮只读检查未发现 `28591` 或 `server_demo` 引用，未修改 Nginx。
- Python `3.9.25`、Flask `3.1.0`、requests `2.25.1` 已齐全，未安装或更新依赖。
- 本地客户端 `flutterdemo/geeguard_flutter/lib/main.dart` 的 `kLocalServerBaseUrl` 已为上述公网地址；此次未修改客户端，未验证设备端实际运行。

## 2026-10-12 真实 iOS 设备验修正（当前有效）

维护前已 sudo 读取服务器 `/root/server_demo_部署说明.md`，并读取本地本说明；远端 `/home/admin2/server_demo/app.py` 与本地旧版本一致。此前 iOS app_id 未登记，加上 GT4 占位配置触发全局 `is_demo_mode()`，设备验未知 app_id 分支直接返回 `demo_mode=true/risk_level=pass`，未请求极验。

- 真实 iOS app_id `x5yrzbp7kzrjikxlpxyskdcfzzn79kwa` 已在 `app.py` 的 `GEE_GUARD_CONFIG` 配置用户授权提供的真实设备验密钥；本说明不记录 key 或 SSH 密码。原 Android 设备验配置保留。源码包含凭证，远端源码权限已设为 admin2 所有、0600，备份按敏感文件管理，不应公开源码或备份。
- 上游地址：`POST https://riskct.geetest.com/g2/api/v1.1/token_query`，JSON 请求，5 秒超时；`sign_token=HMAC-SHA256(app_id + gen_time, private_key)`，`gen_time` 秒，`attr.op_timestamp` 毫秒。
- 设备验未知 app_id、占位 key、空 token、网络异常不再演示放行。上游正常 HTTP 的 JSON 对象原样返回，业务错误 `code/msg/desc/status` 不改写为 pass；非 2xx 保留 `upstream_http_status` 和完整 JSON `upstream_response`，非 JSON/非对象响应返回明确 error。
- `/verify` 保留现有 HTTP 200 业务结果契约（缺失 gee_token 字段或非法 JSON 为 400），调用方必须检查业务 `status`，不能只看 HTTP 200。注册、登录、签到只有设备验明确 `status=success` 且 `data.risk_level=pass` 才继续，设备验错误或任何非 pass 结果均 403 并保留 `risk_data`。
- 本轮仅改设备验配置、设备验请求处理与业务设备验拦截；GT4 行为验证码占位/演示/网络降级仍未改，iOS 设备验 key 不作为 GT4 key 使用，不能据此宣称完整生产安全验收。人脸与业务数据未修改，未编写测试代码。
- 本地 `/Users/huaji/Documents/trae_projects/geetest/server_demo/app.py` 与远端一致；当前 SHA-256：`4a432105f25d5188239b7832f968224096ef2242884917e63688135f054a72bf`。两端 `python3 -m py_compile` 通过。仅 admin2 的 `pm2 restart server_demo && pm2 save`，进程 id 1 online，端口仍为 28591；其他进程未重启。

### 本轮实际验证

2026-10-12 禁用本机环境代理，访问公网 `http://106.14.181.81:28591`：

| 请求                                       | HTTP | 实际结果                                                                                          |
| ------------------------------------------ | ---- | ------------------------------------------------------------------------------------------------- |
| `GET /`                                    | 200  | `status=ok`                                                                                       |
| iOS app_id + 人工无效 token 调用 `/verify` | 200  | `{"code":-50201,"desc":{"type":"defined error"},"msg":"query token parse fail","status":"error"}` |
| 未配置 app_id + 无效 token                 | 200  | `status=error`，`msg=未知的 app_id`                                                               |
| iOS app_id + 空 token                      | 200  | `status=error`，`msg=gee_token is required`                                                       |

无效 token 响应来自实际极验调用，不含 `demo_mode` 或 `risk_level=pass`，证明 iOS 请求进入真实上游并保留解析错误。未提交用户真实设备 token，用户此前 token 可能已使用；不能把无效 token 验证当成真实模拟器/真机风险结果。未模拟网络故障或编写测试脚本，异常分支按源码检查确认不放行。

### 本轮备份与恢复

最新 UTC 备份目录：`/home/admin2/server_demo/backups/device_verify_20261012T050243Z`；包含部署前 `app.py` 和 `/root/server_demo_部署说明.md` 的副本 `server_demo_部署说明.md`。目录 root 所有 0700，文件 root 所有 0600。该备份包含原设备验演示放行逻辑，恢复会重新引入本轮修复的问题，仅用于明确回退。

由 admin2 执行以下恢复（不恢复数据库/人脸数据）：

```bash
cd /home/admin2/server_demo
sudo install -o admin2 -g admin2 -m 600 backups/device_verify_20261012T050243Z/app.py app.py
python3 -m py_compile app.py
pm2 restart server_demo && pm2 save
sudo install -o root -g root -m 600 backups/device_verify_20261012T050243Z/server_demo_部署说明.md /root/server_demo_部署说明.md
```

恢复后必须在 root 说明及本地说明追加实际时间、版本与验证结果，明确演示分支已经恢复；不得将旧版描述视为当前安全状态。服务器当前路径、PM2、端口、Nginx 状态见顶部，常用维护见下文。

## 2026-10-10 历史代码部署与数据边界

先读取两份本地说明及服务器 root 说明，再读取比较远端源码。部署前两份源码已与本地 SHA-256 完全相同，远端人脸模块已按 `user_id` 隔离，不是旧唯一底图版本；原 root 文档仍描述旧接口，现已更新。本轮按当前源码部署要求完成备份、仅上传 `app.py` 和 `face_api.py`、语法及导入路由检查、`pm2 restart server_demo && pm2 save`。

部署后源码校验：

- `app.py`：`bca0b7975e30cc126b967d265a431a78f167fb037a8be090435d4d17c4c3f0a8`
- `face_api.py`：`468ec170daab4ecc487b4555ef6d4e0c36db7142ef69a69967cb65026db2b022`

PM2 已 online，监听核验通过。其他 PM2 服务未重启或修改，原 `chax_relay` 仍 stopped。未上传整个目录、说明文件或业务数据；未修改 `data.json`、`demo.db`、`face_base.json`、`face_bases`，未保存图片、未编写测试代码、未重构风险逻辑。凭证沿用源码，不在说明中记录密码或 key；代码和备份按敏感文件管理。

## 人脸接口契约

- `POST /face/base`、`POST /face/match` 都要求 `user_id` 为去除首尾空白后非空字符串；缺失或非法为 HTTP 400，`user_id 必须是非空字符串`。
- 保存底图传 `user_id`、`image`（Base64 原数据），可选 `filename`、`detection`。各 ID 独立存于 `/home/admin2/server_demo/face_bases/<sha256(user_id.strip().encode('utf-8'))>.json`，首次保存创建目录，同 ID 原子覆盖自己的文件，重启保留。
- 旧 `face_base.json` 不读取、不迁移、不自动关联 ID；旧底图需明确指定 ID 重新登记。
- 比对传 `user_id`、`image`、`threshold`（默认 80，范围 0—100）；未登记 ID 返回 400，提示该 ID 尚未保存底图，不回退其他底图且不请求百度。
- 已登记底图比对使用百度 V3 `/match`，返回真实分数、阈值判断及完整百度 JSON、原始响应、HTTP 状态。详细字段见 `server_demo/SERVER_LOCAL_RUNBOOK.md`。
- 人脸接口无登录、活体或风控前置流程，公网 HTTP 演示接入，不代表生产鉴权。

## 实际备份与恢复

UTC 备份目录：`/home/admin2/server_demo/backups/source_deploy_20261010T031045Z`。
包含原 `app.py`、`face_api.py`、`server_demo_部署说明.md`；目录 root 所有、0700，文件 0600。备份是部署前的实际远端版本，本次源码与备份相同；恢复该备份不会恢复为旧唯一底图版本。

以下由 admin2 执行，仅恢复两份源码和说明，不恢复数据库或底图：

```bash
cd /home/admin2/server_demo
sudo install -o admin2 -g admin2 -m 644 backups/source_deploy_20261010T031045Z/app.py app.py
sudo install -o admin2 -g admin2 -m 644 backups/source_deploy_20261010T031045Z/face_api.py face_api.py
python3 -m py_compile app.py face_api.py
python3 -c "from app import app; print(app.url_map)"
pm2 restart server_demo && pm2 save
sudo install -o root -g root -m 600 backups/source_deploy_20261010T031045Z/server_demo_部署说明.md /root/server_demo_部署说明.md
```

恢复旧说明后必须追加实际恢复时间和状态，避免旧文档接口描述误导。

## 实际验证与限制

2026-10-10 从本机禁用环境代理访问公网，实际收到：

| 请求                                               | HTTP | 结果                                                             |
| -------------------------------------------------- | ---- | ---------------------------------------------------------------- |
| `GET /`                                            | 200  | `status=ok`                                                      |
| `POST /verify {}`                                  | 400  | `gee_token is required or invalid json`                          |
| `POST /face/base {}`                               | 400  | `user_id 必须是非空字符串`                                       |
| `POST /face/match {}`                              | 400  | `user_id 必须是非空字符串`                                       |
| 随机未登记 ID + `image=invalid` 调用 `/face/match` | 400  | 指定 ID 尚未保存底图；三个百度字段为 null                        |
| Android app_id + 无效 token 调用 `/verify`         | 200  | 业务 `status=error`、`code=-50201`、`msg=query token parse fail` |

随机 ID 为 `deployment-unregistered-745320E0-B982-446D-BBE6-2C6693719575`，未保存任何底图。

无效设备 token 的结果只证明该次请求返回极验解析错误、没有演示放行，不能证明真实设备风险检测通过。未进行真实设备 token、GT4 真验证码、真实照片登记、多个已登记 ID 隔离读写或百度真实照片比对验证。原风险逻辑仍存在占位配置及网络异常降级分支，本轮不修改，不能将接口可达等同生产风控验收。

## 常用维护

由 admin2 在服务目录执行：`pm2 list`、`pm2 logs server_demo --lines 50 --nostream`、`pm2 restart server_demo && pm2 save`、`pm2 stop server_demo`。仅进程不存在时执行 `pm2 start app.py --name server_demo --interpreter python3` 并保存。不要使用 root 独立 PM2 管理本服务。

## 历史记录

- 2026-10-07 原人脸接口部署备份：`/home/admin2/server_demo/backups/face_deploy_20261007T075011Z`，当时为唯一底图接口。
- 2026-10-08 SSH banner 阶段 EOF，公网请求 RemoteDisconnected；该轮未上传、备份、重启或更新 root 文档，远端状态当时未知。
- 2026-10-10 最新提供口令认证被拒绝，使用此前成功口令后 SSH 和 sudo 正常；未在任何运维文档保存口令。本次核验及部署结果取代此前未知状态。
