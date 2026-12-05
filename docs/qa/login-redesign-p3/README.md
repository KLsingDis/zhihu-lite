# 登录改造 P3 真机验收截图

设备：Xiaomi M2012K11AC（alioth），Android 13，1080×2400，density 440。
包名：`com.klsing.zhihu.lite`。验收日期：2026-12-05。

截图对应当前门禁下的构建，验收路径见 `docs/open-design/login-redesign-plan.md` §6。

| 文件 | 验收点 |
| --- | --- |
| `01-login-phone.png` | 登录页手机号方式，顶栏返回 + 「登录知乎」+ 三方式分段 |
| `02-login-qr.png` | 扫码方式面板 |
| `03-login-web.png` | 网页方式面板 |
| `04-account-guest.png` | 游客账户页 `LoginGate` |
| `05-follow-guest.png` | 游客关注页 `LoginGate`，不发接口 |
| `06-notification-guest.png` | 游客通知页 `LoginGate`，不发接口 |
| `07-sheet-vote.png` | 游客赞同触发统一底部弹层 |
| `08-sheet-favorite.png` | 游客收藏触发统一底部弹层 |
| `09-dark-logout-confirm.png` | 暗色 + 字体 1.3 下退出确认弹窗 |
| `10-dark-guest-account.png` | 暗色 + 字体 1.3 下游客账户页 `LoginGate` |
| `11-dark-guest-login-notice.png` | 游客首次进入登录页的声明步骤（`login_notice_step_1`），右上角「先逛逛」 |
| `12-guest-error-state.png` | 游客接口被服务端拒绝后的 `home_error_state`，不再无限骨架屏 |
| `13-restored-home.png` | 恢复登录后首页正常加载真实信息流 |
| `14-landscape-logout-dialog.png` | 横屏退出确认弹窗 |
| `15-landscape-account-gate.png` | 横屏游客账户页 `LoginGate` |
| `16-landscape-login-phone.png` | 横屏登录页手机号方式，三方式单行完整 |
| `17-landscape-login-phone-scrolled.png` | 横屏手机号面板滚动后，验证码与提交按钮可达 |
