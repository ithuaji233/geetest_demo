//
//  GeeGuard.h
//  GeeGuardSDK
//
//  Created by NikoXu on 2020/5/29.
//  Copyright © 2020 geetest. All rights reserved.
//

#import <Foundation/Foundation.h>
#import "GeeGuardReceipt.h"

NS_ASSUME_NONNULL_BEGIN

/// 用于匹配 GeeGuard 错误
FOUNDATION_EXPORT NSString * const GeeGuardErrorDomain;

/// GeeGuard 主类
@interface GeeGuard : NSObject

+ (NSString *)sdkVersion;

/// 注册 AppID
///
/// @discussion 尽可能在应用首次启动时调用
/// 
/// @param appId 产品ID
+ (void)registerWithAppID:(NSString *)appId;

/// 注册 AppID
///
/// @discussion 尽可能在应用首次启动时调用, 且尽可能不进行高频的重复调用
///
/// @param appId 产品ID
/// @param completion 处理回调
+ (void)registerWithAppID:(NSString *)appId
               completion:(void (^ _Nullable)(GeeGuardReceipt * _Nullable receipt,
                                              NSError * _Nullable error))completion;

/// 注册 AppID 和服务地址
///
/// @discussion 尽可能在应用启动时调用
///
/// @param appId 产品ID
/// @param serverURL 服务地址
+ (void)registerWithAppID:(NSString *)appId
                serverURL:(nullable NSString *)serverURL;

/// 获取 GeeGuardReceipt
///
/// @discussion 需要先调用 `[GeeGuard registerWithAppID:]` 注册 AppID，
///             如果未注册 AppID，则返回 nil
/// @warning    建议在子线程调用。
///
/// @param data 待签名的业务数据，用于签名校验，不会提交原数据
///
/// @return 获取本地凭据，包含 GeeToken
+ (nullable GeeGuardReceipt *)fetchReceiptWithSignData:(nullable NSData *)data;

/// 提交 GeeGuardReceipt
///
/// @discussion 默认 5s 超时
///
/// @param signData 待签名的数据，用于签名校验，不会提交原数据
/// @param completion 获取会话凭据，包含 GeeToken、respondedGeeToken
+ (void)submitReceiptWithSignData:(nullable NSData *)signData
                       completion:(void (^ _Nullable)(GeeGuardReceipt * _Nullable receipt,
                                                      NSError * _Nullable error))completion;

/// 提交 GeeGuardReceipt
///
/// @param signData 待签名的数据，用于签名校验，不会提交原数据
/// @param timeout 超时时长，默认 5s
/// @param completion 获取会话凭据，包含 GeeToken、respondedGeeToken
+ (void)submitReceiptWithSignData:(nullable NSData *)signData
                          timeout:(NSTimeInterval)timeout
                       completion:(void (^ _Nullable)(GeeGuardReceipt * _Nullable receipt,
                                                      NSError * _Nullable error))completion;

/// 获取 GeeGuardReceipt
/// @param appID 产品ID
/// @param data 待签名的业务数据，用于校验
/// @warning    建议在子线程调用。
///
/// @return 获取离本地凭据，包含 GeeToken
+ (GeeGuardReceipt *)fetchReceiptWithAppID:(nonnull NSString *)appID
                                      data:(nullable NSData *)data DEPRECATED_MSG_ATTRIBUTE("请使用 `+[GeeGuard registerWithAppID:] 和 `+[GeeGuard fetchReceiptWithSignData:]` 方法替换");

/// 提交 GeeGuardReceipt
/// @discussion 默认 5s 超时，请根据业务侧的超时基线进行调整
/// @param appID 产品ID
/// @param data 待签名的业务数据，用于校验
/// @param completion 获取会话凭据，包含 GeeToken、respondedGeeToken。
+ (void)submitReceiptWithAppID:(nonnull NSString *)appID
                          data:(nullable NSData *)data
                    completion:(void (^ _Nullable)(GeeGuardReceipt * _Nullable receipt, NSError * _Nullable error))completion DEPRECATED_MSG_ATTRIBUTE("请使用 `+[GeeGuard registerWithAppID:] 和 `+[GeeGuard submitReceiptWithSignData:completion:]` 方法替换");

@end

NS_ASSUME_NONNULL_END
