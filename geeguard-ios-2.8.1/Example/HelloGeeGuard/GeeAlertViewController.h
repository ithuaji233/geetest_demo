//
//  OLAlertViewController.h
//  OneLoginExample
//
//  Created by Niko Xu on 2025/8/21.
//  Copyright © 2025 geetest. All rights reserved.
//

#import <UIKit/UIKit.h>

NS_ASSUME_NONNULL_BEGIN

typedef void (^GeeAlertAction)(void);

@interface GeeAlertViewController : UIViewController

+ (instancetype)alertWithTitle:(nullable NSString *)title
                       content:(nullable NSAttributedString *)content
             confirmButtonText:(nullable NSString *)confirmText
              cancelButtonText:(nullable NSString *)cancelText
               confirmHandler:(nullable GeeAlertAction)confirmHandler
                cancelHandler:(nullable GeeAlertAction)cancelHandler;

- (instancetype)initWithTitle:(nullable NSString *)title
                      content:(nullable NSAttributedString *)content
            confirmButtonText:(nullable NSString *)confirmText
             cancelButtonText:(nullable NSString *)cancelText
              confirmHandler:(nullable GeeAlertAction)confirmHandler
               cancelHandler:(nullable GeeAlertAction)cancelHandler;

@end

NS_ASSUME_NONNULL_END
