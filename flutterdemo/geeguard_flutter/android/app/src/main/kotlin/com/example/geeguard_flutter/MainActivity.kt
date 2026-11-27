package com.example.geeguard_flutter

import android.os.Bundle
import android.os.Looper
import android.util.Log
import com.geetest.core.GeeGuard
import com.geetest.captcha.GTCaptcha4Client
import com.geetest.captcha.GTCaptcha4Config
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
    private val GT4_ID = "22ea998073763d3c08dc5d80022b1a5d"
    
    private var captchaClient: GTCaptcha4Client? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. 注册极验设备验 SDK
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
            } else if (call.method == "verifyGT4") {
                // 初始化极验验证码 V4
                val config = GTCaptcha4Config.Builder().build()
                captchaClient = GTCaptcha4Client.getClient(this)
                captchaClient?.init(GT4_ID, config)
                
                var hasReplied = false
                
                captchaClient?.addOnSuccessListener { status, response ->
                    if (!hasReplied) {
                        hasReplied = true
                        if (status) {
                            result.success(response)
                        } else {
                            result.error("GT4_VERIFY_ERROR", "用户验证失败", response)
                        }
                    }
                }
                ?.addOnFailureListener { error ->
                    if (!hasReplied) {
                        hasReplied = true
                        result.error("GT4_ERROR", error.toString(), null)
                    }
                }
                
                // 启动验证
                captchaClient?.verifyWithCaptcha()
            } else {
                result.notImplemented()
            }
        }
    }
}
