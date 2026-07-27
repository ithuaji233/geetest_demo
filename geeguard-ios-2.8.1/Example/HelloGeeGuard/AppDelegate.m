//
//  AppDelegate.m
//  HelloGeeGuard
//
//  Created by NikoXu on 2020/6/2.
//  Copyright © 2020 geetest. All rights reserved.
//

#import "AppDelegate.h"

#import <GeeGuardSDK/GeeGuard.h>

#warning 请修改为您的配置
/// TO-DO:
/// 请使用后台账户生成的 APPID
#define APPID @"77d5a3ce97ccff226dcdaaf07d5721f5"
/// 如果需要指定服务地址
#define SubmitServerURL @"https://....."

@interface AppDelegate ()

@end

@implementation AppDelegate


- (BOOL)application:(UIApplication *)application didFinishLaunchingWithOptions:(NSDictionary *)launchOptions {
    // Override point for customization after application launch.

    // 注册你的 AppID
    [GeeGuard registerWithAppID:APPID];
    // 私有化客户可以配置服务地址
    // [GeeGuard registerWithAppID:APPID serverURL:SubmitServerURL];
    
    return YES;
}

@end
