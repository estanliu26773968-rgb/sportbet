"""
首页面对象

作用：
    封装登录后首页欢迎语、快捷入口、顶栏余额展示

对应页面：
    /

维护人：
    SportBet Automation
"""

from playwright.sync_api import Page

from pages.base_page import BasePage


class HomePage(BasePage):
    """
    首页面对象

    功能：
        - 验证欢迎语
        - 读取顶栏余额
        - 快捷入口跳转
    """

    def __init__(self, page: Page) -> None:
        super().__init__(page)
        # 欢迎标题「欢迎回来，{用户名}」
        self.welcome_heading = page.get_by_role("heading").filter(has_text="欢迎回来")
        # 顶栏钱包卡片
        self.wallet_balance_link = page.locator(".wallet-card")
        self.wallet_amount = page.locator(".wallet-amount")
        # 快捷入口链接
        self.sports_quick_entry = page.get_by_role("link", name="体育赛事")
        self.lottery_quick_entry = page.get_by_role("link", name="彩票")
        self.wallet_quick_entry = page.get_by_role("link", name="钱包")

    def open(self) -> None:
        """打开首页，等待欢迎语（需已登录）。"""
        self.goto("/")
        # 首页可能异步拉用户资料，适当延长等待
        self.welcome_heading.wait_for(state="visible", timeout=15000)

    def get_header_balance_text(self) -> str:
        """
        获取顶栏余额文本

        返回：
            格式化后的金额字符串，如「¥1,234.56」
        """
        text = self.wallet_amount.text_content()
        return (text or "").strip()
