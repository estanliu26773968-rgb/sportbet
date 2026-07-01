"""
模拟支付网关页面对象

作用：
    法币充值后跳转的 Mock 支付页，模拟成功/失败

对应页面：
    /pay/mock

维护人：
    SportBet Automation
"""

from playwright.sync_api import Page

from pages.base_page import BasePage


class MockPayPage(BasePage):
    """模拟支付 — WAL-001 / WAL-002 使用。"""

    def __init__(self, page: Page) -> None:
        super().__init__(page)
        self.success_button = page.get_by_role("button", name="模拟支付成功")
        self.fail_button = page.get_by_role("button", name="模拟支付失败")
        self.cancel_button = page.get_by_role("button", name="取消支付")

    def simulate_success(self) -> None:
        """模拟支付成功，触发充值回调入账。"""
        self.success_button.click()

    def simulate_fail(self) -> None:
        """模拟支付失败，余额不应增加。"""
        self.fail_button.click()
