# 概述及资源

GeeGuard iOS SDK 提供给集成 iOS 原生客户端开发的开发者使用, SDK 不依赖任何第三方库。

## 环境需求

条目	|资源 			
------	|------------	
开发目标|兼容 iOS 9+	
开发环境|Xcode 13.0+	
系统依赖|无
SDK 第三方依赖|无			

# 安装

## 获取SDK

请登录后台下载。

## 导入SDK
1. 如果您是手动添加 SDK , 将下载获取的`GeeGuardSDK.xcframework`文件拖拽到工程中, 确保`Copy items if needed`已被勾选。
	
	请使用`Linked Frameworks and Libraries`方式导入 xcframework。在拖入`GeeGuardSDK.xcframework`到工程时后, 还要检查`.xcframework`是否被添加到`PROJECT -> Build Phases -> Linked Frameworks and Libraries`。

2. 针对静态库中的`Category`, 需要在对应target的`Build Settings`->`Other Linker Flags`添加`-ObjC`。

3. 建议在项目工程中的 `PROJECT -> Target -> Capabilities` 中添加 `Access WiFi Information` 
![](./img/capability-wifi.png)

	添加成功后，Xcode 会自动创建 Entitlement

	![](./img/entitlement-wifi.png)
	
4. 设备验 iOS SDK 使用了其中部分函数获取硬盘容量、环境检测信息用于风控目的，涉及 `NSPrivacyAccessedAPICategoryDiskSpace` 和 `NSPrivacyAccessedAPICategoryFileTimestamp` 两个类别，特此说明。

> 苹果在 WWDC23 上发布了应用程序（包括 SDK）的新隐私政策，并有 [Get started with privacy manifests - WWDC23 - Videos - Apple Developer](https://developer.apple.com/videos/play/wwdc2023/10060/) 的单独专题。7 月 27 日苹果发布了此则新闻，新闻称：2023 年秋季开始，如果新上传的应用程序中使用了没有提供隐私清单的相关 API，那么你将会收到一封邮件通知，而从 2024 年春季开始，隐私清单会变成一个强制要求。涉及到的 API 以及使用原因可参考：[Describing use of required reason API | Apple Developer Documentation](https://developer.apple.com/documentation/bundleresources/privacy_manifest_files/describing_use_of_required_reason_api)，如果使用原因未在列表中列出也可直接提交具体使用理由。
如何创建新隐私清单说明，可参考 [Privacy manifest files | Apple Developer Documentation](https://developer.apple.com/documentation/bundleresources/privacy_manifest_files)


# 代码示例

## 导入头文件

在工程中导入验证动态库`GeeGuardSDK.framework`的头文件

```objc
#import <GeeGuardSDK/GeeGuardSDK.h>
```

## 应用启动后立即注册 appID

```objc
// 请使用后台账户生成的 APPID
#define APPID @"abcdef123456********ef1234567890"
// 如果需要指定服务地址
#define SubmitServerURL @"https://....."

- (BOOL)application:(UIApplication *)application didFinishLaunchingWithOptions:(NSDictionary *)launchOptions {
    // Override point for customization after application launch.
    
    // 注册你的 AppID
    [GeeGuard registerWithAppID:APPID];
    // 私有化客户可以配置服务地址
    // [GeeGuard registerWithAppID:APPID serverURL:SubmitServerURL];
    
    return YES;
}
```

## 获取 GeeToken

使用 GeeGuardSDK 对数据进行签名，并获取环境检测 GeeToken:
	

```objc
/**
* 下面两种调用方式根据实际场景二选一
*/

// 请确认已通过 `[GeeGuard registerWithAppID:APPID];` 注册 appID
// 直接获取 GeeToken，需在服务端解析结果
// 此方法为同步
- (void)getGeeToken {
    if (![GeeTermsHelper hasAcceptedTermsWithAlert:YES]) {
        return;
    }
    
    // 唯一标记本次业务的流水号或凭证，用于防止 GeeToken 从业务场景剥离
    // 如果无防止 GeeToken 从业务场景剥离的需求，data 可以传入 nil
    NSData *data = [@"唯一标记本次业务流水号数据或凭证，用于业务关联及校验" dataUsingEncoding:NSUTF8StringEncoding];
    GeeGuardReceipt *receipt = [GeeGuard fetchReceiptWithSignData:data];
    if (receipt) {
        // 随业务数据一同提交，请在服务端获取最终的环境识别结果及指纹
        // 接口参数请参考服务端文档 https://docs.geetest.com/guard/deploy/server
        NSLog(@"GeeToken: %@", receipt.geeToken);
    }
    else {
        NSLog(@"无法获取 GeeGuardReceipt，请检查是否已通过 [[GeeGuard sharedGuard] registerWithAppID:] 注册 AppID");
    }
}

// 请确认已通过 `[GeeGuard registerWithAppID:APPID];` 注册 appID    
// 获取 respondedGeeToken，需在服务端解析结果
// 此方法回调为异步
- (void)getRespondedGeeToken {
    if (![GeeTermsHelper hasAcceptedTermsWithAlert:YES]) {
        return;
    }
    
    // 唯一标记本次业务的流水号或凭证，用于防止 GeeToken 从业务场景剥离
    // 如果无防止 GeeToken 从业务场景剥离的需求，data 可以传入 nil
    NSData *data = [@"唯一标记本次业务流水号数据或凭证，用于业务关联及校验" dataUsingEncoding:NSUTF8StringEncoding];
    
    // 请注意避免 block 循环引用
    [GeeGuard submitReceiptWithSignData:data completion:^(GeeGuardReceipt * _Nullable receipt, NSError * _Nullable error) {
        if (!error) {
            // 随业务数据一同提交，请在服务端获取最终的环境识别结果及指纹
            // 接口参数请参考服务端文档 https://docs.geetest.com/guard/deploy/server
            NSLog(@"RespondedGeeToken: %@", receipt.respondedGeeToken);
        }
        else {
            NSLog(@"error code: %ld", error.code);
            NSLog(@"error: %@", error.userInfo.description);
            
            if (error.code == -300 || error.code == -500 || error.code == -501) {
                            
                //  TODO: 当因网络或服务响应失败无法获取 respondedGeeToken 时，可降级使用 geetoken
                // 随业务数据一同提交，请在服务端获取最终的环境识别结果及指纹
                // 接口参数请参考服务端文档 https://docs.geetest.com/guard/deploy/server
                NSLog(@"geeToken: %@", receipt.geeToken);
                NSLog(@"Original response: %@", receipt.originalResponse);
            }
        }
    }];
}
```

### 错误码清单

其中异步获取方法 `submitReceiptWithSignData:completion:` 中可能返回的错误码有：

错误码|描述|
----|-----|
-200|未注册 AppID，请在启动后注册 AppID|
-300|网络错误，详细见错误对象的 `userInfo` 中的信息|
-500|服务响应格式异常，详细请查看 `receipt.originalResponse`|
-501|服务响应失败，详细请查看 `receipt.originalResponse` 提供给技术支持|

## 查询 GeeToken 结果

将 respondedGeeToken 或 GeeToken 跟随业务数据一起提交到业务的服务端，服务端再向极验设备指纹服务查询结果。详细见 [服务端文档](https://docs.geetest.com/guard/deploy/server)。
