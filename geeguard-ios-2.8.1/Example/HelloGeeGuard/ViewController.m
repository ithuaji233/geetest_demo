//
//  ViewController.m
//  HelloGeeGuard
//
//  Created by NikoXu on 2020/6/2.
//  Copyright © 2020 geetest. All rights reserved.
//

#import "ViewController.h"
#import <GeeGuardSDK/GeeGuardSDK.h>
#import "GeeTermsHelper.h"

@interface ViewController ()

@property (strong, nonatomic) IBOutlet UIButton *baseBtn;
@property (strong, nonatomic) IBOutlet UIButton *advanceBtn;


@end

@implementation ViewController

- (void)viewDidLoad {
    [super viewDidLoad];
    
    [self.baseBtn addTarget:self action:@selector(getGeeToken) forControlEvents:UIControlEventTouchUpInside];
    [self.advanceBtn addTarget:self action:@selector(getRespondedGeeToken) forControlEvents:UIControlEventTouchUpInside];
}

- (void)viewDidAppear:(BOOL)animated {
    [super viewDidAppear:animated];
    
    if (![GeeTermsHelper  hasAcceptedTermsWithAlert:NO]) {
        [GeeTermsHelper showTermsAlertFrom:self onAccept:nil];
    }
}

/**
*   建议优先使用 `+[GeeGuard submitReceiptWithSignData:completion:]`
*/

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

// 请确认已通过 `[GeeGuard registerWithAppID:APPID];` 注册 appID
// 直接获取 GeeToken，需在服务端解析结果
// 此方法为同步
//- (void)getGeeToken {
//    if (![GeeTermsHelper hasAcceptedTermsWithAlert:YES]) {
//        return;
//    }
//    
//    dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT, 0), ^{
//        // 唯一标记本次业务的流水号或凭证，用于防止 GeeToken 从业务场景剥离
//        // 如果无防止 GeeToken 从业务场景剥离的需求，data 可以传入 nil
//        NSData *data = [@"唯一标记本次业务流水号数据或凭证，用于业务关联及校验" dataUsingEncoding:NSUTF8StringEncoding];
//        GeeGuardReceipt *receipt = [GeeGuard fetchReceiptWithSignData:data];
//        if (receipt) {
//            // 随业务数据一同提交，请在服务端获取最终的环境识别结果及指纹
//            // 接口参数请参考服务端文档 https://docs.geetest.com/guard/deploy/server
//            NSLog(@"GeeToken: %@", receipt.geeToken);
//        }
//        else {
//            NSLog(@"无法获取 GeeGuardReceipt，请检查是否已通过 [[GeeGuard sharedGuard] registerWithAppID:] 注册 AppID");
//        }
//    });
//}


@end
