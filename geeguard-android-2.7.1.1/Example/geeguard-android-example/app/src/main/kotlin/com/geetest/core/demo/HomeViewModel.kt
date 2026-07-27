package com.geetest.core.demo

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import com.geetest.core.GeeGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class HomeViewModel : ViewModel() {
    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text

    // 获取 respondedGeeToken，需在服务端解析结果
    // 此方法回调为异步
    suspend fun submitClick(context: Context) = withContext(Dispatchers.IO) {
        // 唯一标记本次业务的流水号或凭证，用于防止 GeeToken 从业务场景剥离
        // 如果无防止 GeeToken 从业务场景剥离的需求，data 可以传入 null
        val data = "唯一标记本次业务的流水号或凭证，用于防止 GeeToken 从业务场景剥离"

        GeeGuard.submitReceipt(context, data) { status, receipt ->
            when (status) {
                // SDK 提交成功, 可以正常提交 respondedGeeToken 查询结果
                200 -> _text.value = receipt.respondedGeeToken

                // 仅当给 SDK 传入的 appId 或 Context 为空时会触发, 请检查传参是否有效
                -200 -> _text.value = "Invalid appId or Context os null"

                // 服务器响应失败, 其中 -300 为网络错误, -500 为服务响应格式异常, -501 为服务响应失败, 详情请查看服务端原始返回信息 receipt.originalResponse
                // TODO: 此时可降级使用 receipt.geeToken (geeToken 长度约为 4000, respondedGeeToken 长度约为 1000) 进行查询
                -300, -500, -501 -> {
                    // 服务端响应 body 原文
                    _text.value = receipt.originalResponse
                    // 也可以降级提交 geeToken 进行查询
                    Log.e("GeeGuard SubmitReceipt", receipt.geeToken)
                }

                // 暂无其他错误码
                else -> throw IllegalStateException("Unexpected error code")
            }
        }
    }

    // 直接获取 GeeToken，需在服务端解析结果
    // 此方法为同步，请注意不要在主线程 fetchReceipt, 否则会阻塞主线程
    suspend fun fetchClick(context: Context): Unit = withContext(Dispatchers.IO) {
        // 唯一标记本次业务的流水号或凭证，用于防止 GeeToken 从业务场景剥离
        // 如果无防止 GeeToken 从业务场景剥离的需求，data 可以传入 null
        val data = "唯一标记本次业务的流水号或凭证，用于防止 GeeToken 从业务场景剥离"

        val receipt = GeeGuard.fetchReceipt(context, data)
        // 由于 SDK 不方便引入 androidx.annotation, Kotlin 可能无法正确处理 SDK 返回的可空类型,
        // 接入时请处理 GeeGuardReceipt 为空的可能性
        if (receipt != null) {
            // 随业务数据一同提交，请在服务端获取最终的环境识别结果及指纹
            // 接口参数请参考服务端文档
            _text.value = "GeeToken: ${receipt.geeToken}"
        } else {
            _text.value = "无法获取 GeeGuardReceipt，请检查是否已通过 GeeGuard.register(appId) 注册 AppID"
        }
    }

    // 新增：一键获取并发送到本地服务器进行验证
    suspend fun verifyClick(context: Context): Unit = withContext(Dispatchers.IO) {
        _text.value = "【状态】正在获取 GeeToken..."
        val data = "测试远程服务器验证"
        
        val receipt = GeeGuard.fetchReceipt(context, data)
        if (receipt != null) {
            sendTokenToServer(receipt.geeToken)
        } else {
            _text.value = "无法获取 GeeGuardReceipt，请检查是否已通过 GeeGuard.register(appId) 注册 AppID"
        }
    }

    suspend fun verifyManualToken(token: String): Unit = withContext(Dispatchers.IO) {
        if (token.isBlank()) {
            _text.value = "请输入 GeeToken"
            return@withContext
        }
        sendTokenToServer(token.trim())
    }

    private fun sendTokenToServer(geeToken: String) {
        _text.value = "【状态】成功获取 GeeToken\n长度: ${geeToken.length}\n正在发送给远程服务器 (YOUR_SERVER_IP:28591)..."
        
        try {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .build()

            val json = JSONObject()
            json.put("gee_token", geeToken)
            
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val body = json.toString().toRequestBody(mediaType)
            
            val request = Request.Builder()
                .url("http://YOUR_SERVER_IP:28591/verify")
                .post(body)
                .build()
            
            val response = client.newCall(request).execute()
            val resultBody = response.body?.string() ?: ""
            
            if (response.isSuccessful) {
                try {
                    val resultJson = JSONObject(resultBody)
                    _text.value = "【验证成功】\n服务端返回结果：\n${resultJson.toString(4)}"
                } catch (e: Exception) {
                    _text.value = "【验证成功但解析返回数据失败】\n原始返回：\n$resultBody"
                }
            } else {
                _text.value = "【请求失败】\nHTTP 状态码: ${response.code}\n错误信息: $resultBody"
            }
        } catch (e: Exception) {
            _text.value = "【网络异常】\n请求远程服务器失败。\n请检查:\n1. 你的服务器 YOUR_SERVER_IP 的 28591 端口是否已经在安全组/防火墙中放行（很重要！）\n2. 手机网络是否正常\n\n错误详情: ${e.javaClass.simpleName} - ${e.message}"
        }
    }
}
