import Flutter
import UIKit
import GeeGuardSDK
import GTCaptcha4

@main
@objc class AppDelegate: FlutterAppDelegate, FlutterImplicitEngineDelegate, GTCaptcha4SessionTaskDelegate {
  
  var gt4Result: FlutterResult?

  override func application(
    _ application: UIApplication,
    didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
  ) -> Bool {
    // 初始化 GeeGuard 设备验
    GeeGuard.register(withAppID: "x5yrzbp7kzrjikxlpxyskdcfzzn79kwa")

    return super.application(application, didFinishLaunchingWithOptions: launchOptions)
  }

  func didInitializeImplicitFlutterEngine(_ engineBridge: FlutterImplicitEngineBridge) {
    GeneratedPluginRegistrant.register(with: engineBridge.pluginRegistry)
    let registrar = engineBridge.pluginRegistry.registrar(forPlugin: "GeetestPlugin")!
    let geetestChannel = FlutterMethodChannel(name: "com.geetest.geeguard/api",
                                              binaryMessenger: registrar.messenger())

    geetestChannel.setMethodCallHandler({
      (call: FlutterMethodCall, result: @escaping FlutterResult) -> Void in
      if call.method == "fetchReceipt" {
          // 获取设备指纹
          DispatchQueue.main.async {
              GeeGuard.submitReceipt(withSign: nil) { receipt, error in
                  DispatchQueue.main.async {
                      if let token = receipt?.respondedGeeToken, !token.isEmpty {
                          result(token)
                      } else if let token = receipt?.geeToken, !token.isEmpty {
                          result(token)
                      } else {
                          result(FlutterError(code: "UNAVAILABLE",
                                            message: error?.localizedDescription ?? "Failed to get GeeToken",
                                            details: nil))
                      }
                  }
              }
          }
      } else if call.method == "verifyGT4" {
          // 极验行为验证
          DispatchQueue.main.async {
              self.gt4Result = result
              let captchaSession = GTCaptcha4Session(captchaID: "YOUR_GT4_IOS_ID")
              captchaSession.delegate = self
              captchaSession.verify()
          }
      } else {
          result(FlutterMethodNotImplemented)
      }
    })
  }

  // GT4 Delegate
  func gtCaptchaSession(_ captchaSession: GTCaptcha4Session, didReceive status: String, result resultDict: [AnyHashable : Any]?) {
      if status == "1" { // 成功
          if let res = resultDict,
             let data = try? JSONSerialization.data(withJSONObject: res, options: []),
             let jsonString = String(data: data, encoding: .utf8) {
              if let result = self.gt4Result {
                  result(jsonString)
                  self.gt4Result = nil
              }
          } else {
              if let result = self.gt4Result {
                  result(FlutterError(code: "GT4_VERIFY_ERROR", message: "Result parsing failed", details: nil))
                  self.gt4Result = nil
              }
          }
      } else { // 失败或取消
          if let result = self.gt4Result {
              result(FlutterError(code: "GT4_ERROR", message: "User cancelled or failed", details: nil))
              self.gt4Result = nil
          }
      }
  }

  func gtCaptchaSession(_ captchaSession: GTCaptcha4Session, didReceiveError error: GTC4Error) {
      let errorMsg = error.msg ?? "Unknown error"
      if let result = self.gt4Result {
          result(FlutterError(code: "GT4_ERROR", message: errorMsg, details: nil))
          self.gt4Result = nil
      }
  }
}
