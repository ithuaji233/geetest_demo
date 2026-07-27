# 极验设备验 (GeeGuard) Flutter 接入测试指南

极验官方的设备验 Flutter SDK 通常需要向商务经理单独获取。不过既然你本地已经有了 Android 版的 SDK，我们可以直接通过 Flutter 的 **MethodChannel** 机制，将原生 Android SDK 包装给 Flutter 调用。

以下是完整的 Flutter 测试应用编写步骤与代码：

## 1. 创建 Flutter 项目

打开终端，进入目录并创建项目：
```bash
cd /Users/huaji/Documents/trae_projects/geetest/flutterdemo
flutter create geeguard_flutter
cd geeguard_flutter
```

## 2. Android 端原生配置

### 2.1 引入 Android SDK (AAR)
在 `android/app` 目录下新建 `libs` 文件夹，然后将你本地的极验 SDK 复制进去：
```bash
mkdir -p android/app/libs
cp ../../geeguard-android-2.7.1.1/SDK/geetest_geeguard_android_v2.7.1.1_20250721.aar android/app/libs/
```

### 2.2 修改 `android/app/build.gradle`
打开 `android/app/build.gradle`，在 `dependencies` 中添加对 AAR 的依赖：
```gradle
dependencies {
    // 引入极验设备验 SDK
    implementation fileTree(dir: 'libs', include: ['*.aar'])
}
```

### 2.3 修改 `AndroidManifest.xml`
打开 `android/app/src/main/AndroidManifest.xml`，添加必要的网络权限，并允许明文 HTTP 请求（为了测试发往 YOUR_SERVER_IP:28591）：
```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <!-- 极验所需网络与设备状态权限 -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />

    <application
        android:label="geeguard_flutter"
        android:name="${applicationName}"
        android:icon="@mipmap/ic_launcher"
        android:usesCleartextTraffic="true"> <!-- 允许 HTTP 请求 -->
        ...
```

### 2.4 编写 MethodChannel 原生代码 (`MainActivity.kt`)
打开 `android/app/src/main/kotlin/com/example/geeguard_flutter/MainActivity.kt`，编写与 Flutter 通信的逻辑：

```kotlin
package com.example.geeguard_flutter

import android.os.Bundle
import com.geetest.core.GeeGuard
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity: FlutterActivity() {
    private val CHANNEL = "com.geetest.geeguard/api"
    private val APP_ID = "oso79yoc2iiei5lzgoimfr3xn154jtee"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. 注册极验 SDK
        GeeGuard.register(this.application, APP_ID)
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            if (call.method == "fetchReceipt") {
                // 异步获取 GeeToken
                CoroutineScope(Dispatchers.IO).launch {
                    val data = "Flutter测试请求"
                    val receipt = GeeGuard.fetchReceipt(context, data)
                    
                    withContext(Dispatchers.Main) {
                        if (receipt != null) {
                            result.success(receipt.geeToken)
                        } else {
                            result.error("UNAVAILABLE", "获取 GeeToken 失败，请检查配置", null)
                        }
                    }
                }
            } else {
                result.notImplemented()
            }
        }
    }
}
```

## 3. Flutter 端 UI 与逻辑 (`lib/main.dart`)

首先，在项目根目录的 `pubspec.yaml` 中添加 HTTP 请求库：
```bash
flutter pub add http
```

然后，替换 `lib/main.dart` 的全部内容：

```dart
import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;

void main() {
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'GeeGuard Flutter Demo',
      theme: ThemeData(primarySwatch: Colors.blue),
      home: const GeeGuardTestPage(),
    );
  }
}

class GeeGuardTestPage extends StatefulWidget {
  const GeeGuardTestPage({super.key});

  @override
  State<GeeGuardTestPage> createState() => _GeeGuardTestPageState();
}

class _GeeGuardTestPageState extends State<GeeGuardTestPage> {
  // 定义与 Android 通信的 Channel
  static const platform = MethodChannel('com.geetest.geeguard/api');
  
  String _logText = "等待操作...";
  String _geeToken = "";

  void _appendLog(String text) {
    setState(() {
      _logText = "$text\n\n$_logText";
    });
  }

  // 1. 获取 GeeToken
  Future<void> _fetchGeeToken() async {
    _appendLog("【状态】正在调用原生 SDK 获取 GeeToken...");
    try {
      final String token = await platform.invokeMethod('fetchReceipt');
      setState(() {
        _geeToken = token;
      });
      _appendLog("【成功】获取 GeeToken 成功！长度: ${token.length}");
    } on PlatformException catch (e) {
      _appendLog("【错误】获取失败: '${e.message}'.");
    }
  }

  // 2. 发送到服务器验证
  Future<void> _verifyToken() async {
    if (_geeToken.isEmpty) {
      _appendLog("【提示】请先获取 GeeToken");
      return;
    }

    _appendLog("【状态】正在发送到远程服务器 YOUR_SERVER_IP:28591...");
    try {
      final response = await http.post(
        Uri.parse('http://YOUR_SERVER_IP:28591/verify'),
        headers: <String, String>{
          'Content-Type': 'application/json; charset=UTF-8',
        },
        body: jsonEncode(<String, String>{
          'gee_token': _geeToken,
        }),
      ).timeout(const Duration(seconds: 15));

      if (response.statusCode == 200) {
        // 格式化 JSON 输出
        var decoded = jsonDecode(response.body);
        var prettyJson = const JsonEncoder.withIndent('  ').convert(decoded);
        _appendLog("【验证成功】服务器返回:\n$prettyJson");
      } else {
        _appendLog("【请求失败】状态码: ${response.statusCode}, 返回: ${response.body}");
      }
    } catch (e) {
      _appendLog("【网络异常】请求失败，请检查服务器防火墙及手机网络。\n错误详情: $e");
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('极验设备验 Flutter 测试')),
      body: Padding(
        padding: const EdgeInsets.all(16.0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            ElevatedButton(
              onPressed: _fetchGeeToken,
              child: const Text('1. 获取 GeeToken (调用原生)'),
            ),
            const SizedBox(height: 10),
            ElevatedButton(
              onPressed: _verifyToken,
              child: const Text('2. 发送验证 (请求 YOUR_SERVER_IP)'),
            ),
            const SizedBox(height: 20),
            const Text("执行日志:", style: TextStyle(fontWeight: FontWeight.bold)),
            const SizedBox(height: 10),
            Expanded(
              child: Container(
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: Colors.grey[200],
                  borderRadius: BorderRadius.circular(8),
                ),
                child: SingleChildScrollView(
                  child: Text(_logText, style: const TextStyle(fontSize: 13)),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
```

## 4. 运行测试
完成上述配置后，在终端执行以下命令即可在连接的手机或模拟器上运行这个 Flutter 应用：
```bash
cd geeguard_flutter
flutter run
```