"""
页面基类

作用：
    所有 Page Object 的公共父类，封装导航、Element Plus 消息等待等通用操作。

设计思路：
    POM 模式中 BasePage 减少重复代码；
    统一 wait_for_success_message 适配 SportBet 使用的 el-message 组件。

维护人：
    SportBet Automation
"""

import re
from playwright.sync_api import Page, expect


class BasePage:
    """
    页面基类

    功能：
        - goto 导航
        - 等待成功/失败全局提示
    """

    def __init__(self, page: Page) -> None:
        # Playwright Page 对象，所有元素定位都基于 page
        self.page = page

    def goto(self, path: str) -> None:
        """
        打开站内路径

        参数：
            path：如 /login、/sports（base_url 在 conftest 中配置）
        """
        # wait_until=domcontentloaded：DOM 就绪即可操作，比 networkidle 更快
        self.page.goto(path, wait_until="domcontentloaded")

    def wait_for_success_message(self, text: str | None = None, timeout: int = 10000) -> None:
        """
        等待绿色成功提示（el-message--success）

        参数：
            text：可选，匹配提示文案子串
        """
        locator = self.page.locator(".el-message--success")
        if text:
            locator = locator.filter(has_text=text).first
        else:
            locator = locator.first
        # 显式等待可见，避免提示动画未完成就继续断言
        locator.wait_for(state="visible", timeout=timeout)

    def wait_for_error_message(self, text: str | None = None, timeout: int = 10000) -> None:
        """等待错误或警告提示（登录失败、余额不足等）。"""
        locator = self.page.locator(".el-message--error, .el-message--warning")
        if text:
            locator = locator.filter(has_text=text).first
        else:
            locator = locator.first
        locator.wait_for(state="visible", timeout=timeout)

    def heading(self, name: str):
        """按 role=heading 定位标题，供子类复用。"""
        return self.page.get_by_role("heading", name=name)
