"""
个人中心页面对象

作用：
    封装退出登录等账户操作（冒烟 P0-003 使用）

对应页面：
    /profile

维护人：
    SportBet Automation
"""

from playwright.sync_api import Page

from pages.base_page import BasePage


class ProfilePage(BasePage):
    """个人中心 — 退出登录、刷新资料。"""

    def __init__(self, page: Page) -> None:
        super().__init__(page)
        self.page_title = page.get_by_role("heading", name="个人中心")
        self.logout_button = page.get_by_role("button", name="退出登录")
        self.refresh_button = page.get_by_role("button", name="刷新资料")

    def open(self) -> None:
        self.goto("/profile")
        self.page_title.wait_for(state="visible")

    def logout(self) -> None:
        """点击退出登录，预期跳转 /login。"""
        self.logout_button.click()
