//
//  GeeGuardReceipt.h
//  GeeGuardSDK
//
//  Created by NikoXu on 2022/4/24.
//  Copyright © 2022 geetest. All rights reserved.
//

#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

@interface GeeGuardReceipt : NSObject

/// 当前的产品ID
@property (nonatomic, strong, nullable) NSString *appID;

/// 可用于提交查询
/// 优先建议使用 respondedGeeToken
@property (nonatomic, strong, nullable) NSString *geeToken;
/// localID
@property (nonatomic, strong, nullable) NSString *geeID;
/// 指纹创建时间
@property (nonatomic, strong, nullable) NSString *geeIDTimestamp;

/// 服务返回，用于业务方服务查询校验
/// 仅在提交接口返回，否则为 nil
@property (nonatomic, strong, nullable) NSString *respondedGeeToken;
/// 服务返回的原始响应
/// 仅在提交接口返回，否则为 nil
@property (nonatomic, strong, nullable) NSData *originalResponse;

@end

NS_ASSUME_NONNULL_END
