Pod::Spec.new do |s|
  s.name             = 'GeetestSDK'
  s.version          = '1.0.0'
  s.summary          = 'Geetest SDK'
  s.homepage         = 'https://www.geetest.com'
  s.license          = { :type => 'MIT' }
  s.author           = { 'Geetest' => 'developer@geetest.com' }
  s.source           = { :path => '.' }
  s.platform         = :ios, '12.0'

  s.vendored_frameworks = 'GeeGuardSDK.xcframework', 'GTCaptcha4.xcframework'
  s.resource = 'GTCaptcha4.bundle'
end