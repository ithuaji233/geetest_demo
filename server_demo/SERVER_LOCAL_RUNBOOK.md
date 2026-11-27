# 本机服务器运行说明

## 位置与启动

- 服务目录：`/Users/huaji/Documents/trae_projects/geetest/server_demo`。
- 入口 `app.py`，人脸模块 `face_api.py`；执行 `python3 app.py`，监听 `0.0.0.0:28591`。
- 本机地址 `http://127.0.0.1:28591`；Android Emulator 访问宿主机为 `http://10.0.2.2:28591`。
- 本机直接运行 Python，不使用 PM2 或 Nginx；维护前阅读本文件。
- 客户端 `flutterdemo/geeguard_flutter/lib/main.dart` 的 `kLocalServerBaseUrl` 当前已切换为 `http://106.14.181.81:28591`，不是本机地址；此次未修改客户端或验证设备端实际运行。
- 接口：`GET /`、`POST /verify`、`POST /register`、`POST /login`、`POST /checkin`、`POST /face/base`、`POST /face/match`。

## 极验现有逻辑及限制

当前源码 Android 配置使用现有配置值，iOS 仍为占位配置。已配置的 app_id 会请求极验服务端；占位或未知配置及网络异常存在原有演示/离线降级分支。不能将接口可达视为生产风控验收，此次部署不重构该逻辑。人脸接口不使用该降级逻辑。

## 人脸接口

通过 Flask Blueprint 注册。客户端直接请求百度 detect 获取完整检测 JSON，服务端没有 detect 接口。人脸接口不要求登录、极验、实名或风控；沿用模块现有百度 Bearer 配置，无需环境变量，禁止打印或在文档记录凭证。

两个接口必须传 `user_id`：任意非空字符串，执行 `strip()` 后作为 ID；支持中文和特殊字符，无默认 ID。缺失、非字符串或去空白后为空返回 HTTP 400，`user_id 必须是非空字符串`。

### 保存底图

`POST /face/base`：

```json
{"user_id":"测试用户甲","image":"图片 Base64 原数据","filename":"base.jpg","detection":{"客户端百度检测完整JSON":"原样保存"}}
```

成功返回 `status=success`、`msg=底图保存成功`，`data` 包含规范化 `user_id`、`filename`、UTC ISO 8601 `updated_at`。

本地目录 `/Users/huaji/Documents/trae_projects/geetest/server_demo/face_bases`，基于模块路径，不受启动工作目录影响，首次保存创建。每个 ID 对应 `sha256(user_id.strip().encode('utf-8')).hexdigest() + '.json'`，ID 不直接用于路径。JSON 包含 `user_id`、`image`、`filename`、`detection`、`updated_at`。同 ID 仅覆盖自己的文件，同目录 UUID 临时写入后原子 replace；同 ID 并发以最后完成 replace 为准，重启保留。

旧 `face_base.json` 保留、不读取、不迁移、不关联任何 ID；旧底图需明确指定 ID 重新登记，不迁移数据库或其他数据。

### 比对人脸

`POST /face/match`：

```json
{"user_id":"测试用户甲","image":"待比对图片 Base64 原数据","threshold":80}
```

只读取该规范化 ID 的底图。未登记返回 HTTP 400，`user_id=测试用户甲 尚未保存底图，请先使用该 ID 调用 /face/base`，不回退其他 ID 或旧底图，不调用百度。

`threshold` 默认 80，为 0—100 的数字。图片为 Base64 原数据，不带 `data:image/...;base64,` 前缀。

百度地址 `https://aip.baidubce.com/rest/2.0/face/v3/match`；两张图片 `image_type=BASE64`、`face_type=LIVE`、`quality_control=NONE`、`liveness_control=NONE`，超时 30 秒。

返回 `status`、`msg`、`data`；成功 data 包含 `user_id`、`base_filename`、`base_updated_at`、真实 `score`、`threshold`、`is_same_person`（score >= threshold）。附完整 `baidu_response`、`baidu_raw_response`、`baidu_http_status`。未调用百度时三个字段为 null；上游非 JSON 仍保留原始 body 和 HTTP 状态码；业务错误透传百度响应。不伪造分数，不演示放行。

参数错误或无底图 400，底图读写失败 500，百度网络/HTTP/业务/分数异常 502，超时 504。

## 本机维护

依赖 Flask、requests，无新增第三方依赖。修改后停止原进程再执行 `python3 app.py`；语法检查 `python3 -m py_compile app.py face_api.py`，不编写测试代码。

删除指定 ID 底图仅删除其 SHA-256 JSON；不要误删其他 ID 或旧文件。保存失败检查目录写权限，读取失败按同 ID 重新保存。百度错误查看 JSON、原始 body、HTTP 状态，不打印凭证。

## 云端部署与交接（2026-10-10 已完成）

- SSH `106.14.181.81:22`，用户 `admin2`；维护前先读 `/root/server_demo_部署说明.md`。
- 代码及工作目录 `/home/admin2/server_demo`，底图目录 `/home/admin2/server_demo/face_bases`。
- admin2 的 PM2 `server_demo`，fork/python3，入口 app.py；`pm2 restart server_demo && pm2 save`，保存 `/home/admin2/.pm2/dump.pm2`。不要使用 root 独立 PM2。
- 公网 `http://106.14.181.81:28591`，监听 `0.0.0.0:28591`；无本服务 Nginx 代理或配置。只读检查 `/etc/nginx` 无 28591/server_demo 引用。
- Python 3.9.25、Flask 3.1.0、requests 2.25.1 已满足，无依赖安装。
- 本轮先比对确认远端两份源码与本地相同、已按 ID 隔离，原 root 文档旧接口说明已纠正。创建实际备份后仅上传 app.py、face_api.py，完成语法、导入路由、PM2 重启保存和监听检查，online。
- 未上传本说明或整个目录，未修改 `data.json`、`demo.db`、`face_base.json`、`face_bases`、其他 PM2 服务；未保存图片、未编写测试代码。

### 备份及恢复

实际 UTC 备份 `/home/admin2/server_demo/backups/source_deploy_20261010T031045Z`，包含原 app.py、face_api.py、server_demo_部署说明.md，root 目录0700、文件0600。源码备份与本次上传相同，不是旧唯一底图版本。

由 admin2 执行：

```bash
cd /home/admin2/server_demo
sudo install -o admin2 -g admin2 -m 644 backups/source_deploy_20261010T031045Z/app.py app.py
sudo install -o admin2 -g admin2 -m 644 backups/source_deploy_20261010T031045Z/face_api.py face_api.py
python3 -m py_compile app.py face_api.py
python3 -c "from app import app; print(app.url_map)"
pm2 restart server_demo && pm2 save
sudo install -o root -g root -m 600 backups/source_deploy_20261010T031045Z/server_demo_部署说明.md /root/server_demo_部署说明.md
```

只恢复代码及说明，不恢复数据。恢复说明后追加实际时间和状态，旧说明的唯一底图描述不适用于当前代码。

### 实际公网验证及范围

禁用本机环境代理后：GET / 为200；/verify 空JSON为400（缺token）；两个人脸接口空JSON为400（user_id 必须是非空字符串）；随机未登记 ID 加 image=invalid 的 /face/match 为400（指定 ID 尚未保存底图，三个百度字段null）。未保存图片。

Android app_id 加无效token调用 /verify：HTTP200，业务 status=error、code=-50201、msg=query token parse fail。只证明本次未演示放行，不代表真实设备风险验证通过。未验证真实设备token、GT4真验证码、照片登记、多个已登记 ID 隔离读写或百度真实照片比对。

2026-10-08 曾发生 SSH banner EOF 和公网 RemoteDisconnected，彼时未部署；本次2026-10-10实际结果取代此前未知状态。详细源码哈希、历史及验收记录见本地 `server_demo_deployment.md` 和服务器 root 说明。不在文档保存密码或 key。
