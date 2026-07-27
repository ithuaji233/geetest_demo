//
//  GeeGuardServerConfiguration.h
//  GeeGuardSDK
//
//  Created by Niko Xu on 2025/8/14.
//  Copyright © 2025 geetest. All rights reserved.
//

#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

@interface GeeGuardServerConfiguration : NSObject

/// 不带 endpoint 的服务地址，内部将与预定好的 endpoint 自动拼接
/// @discussion 不带 endpoint，但是如果有 path，需带上 path，例如 @"https://xxx.yyy.com/path/"；
///             请注意 `baseServerURL` 与 register 中的 `serverURL` 并不一致；
@property (nonatomic, strong) NSString *baseServerURL;

/// 接口超时时间
/// 默认为 8 秒
@property (nonatomic, assign) NSTimeInterval timeout;


///  便利构造 GeeGuardServerConfiguration
/// @param baseServerURL 不带 endpoint 的服务地址
/// @param timeout 接口超时时间
+ (GeeGuardServerConfiguration *)configWithBaseServerURL:(NSString *)baseServerURL
                                                 timeout:(NSTimeInterval)timeout;

@end

NS_ASSUME_NONNULL_END
