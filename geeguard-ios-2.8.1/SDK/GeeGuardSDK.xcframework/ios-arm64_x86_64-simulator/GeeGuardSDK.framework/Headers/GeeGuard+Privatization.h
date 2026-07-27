//
//  GeeGuard+Privatization.h
//  GeeGuardSDK
//
//  Created by Niko Xu on 2025/8/13.
//  Copyright © 2025 geetest. All rights reserved.
//

#import "GeeGuard.h"
#import "GeeGuardServerConfiguration.h"

NS_ASSUME_NONNULL_BEGIN

/// @discussion 内部对 `GeeGuard` 部分方法进行了复写，
///             请勿将 `GeeGuard` 与 `GeeGuard+Privatization` 混用
@interface GeeGuard (Privatization)

/// 注册 AppID 和服务地址
///
/// @discussion 尽可能在应用启动时调用;
///             特定业务使用;
///
/// @param appId 产品ID
/// @param serverConfig 服务配置
/// @param completion 处理回调
+ (void)registerWithAppID:(NSString *)appId
             serverConfig:(GeeGuardServerConfiguration *)serverConfig
               completion:(void (^ _Nullable)(GeeGuardReceipt * _Nullable receipt,
                                              NSError * _Nullable error))completion DEPRECATED_MSG_ATTRIBUTE("私有化请使用 `+[GeeGuardPrivatization registerWithAppID:serverConfig:completion:]` 方法替换，避免意外的逻辑调用");

@end

NS_ASSUME_NONNULL_END
