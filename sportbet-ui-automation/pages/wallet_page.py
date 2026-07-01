"""
钱包页面对象

作用：
    封装法币充值、USDT 提款、余额展示

对应页面：
    /wallet

维护人：
    SportBet Automation
"""

from playwright.sync_api import Page

from pages.base_page import BasePage


class WalletPage(BasePage):
    """
    钱包页面对象

    功能：
        - 法币充值下单
        - USDT 提款申请
        - 读取可用余额展示
    """

    def __init__(self, page: Page) -> None:
        super().__init__(page)
        self.page_title = page.get_by_role("heading", name="我的钱包")
        self.recharge_tab = page.get_by_role("button", name="充值")
        self.withdraw_tab = page.get_by_role("button", name="提款")
        self.refresh_balance_button = page.get_by_role("button", name="刷新")
        # 余额概览区「可用余额」卡片
        self.available_balance_tile = page.locator(".balance-item").filter(has_text="可用余额").first
        self.fiat_recharge_tab = page.get_by_role("button", name="法币充值")
        self.channel_select = page.get_by_label("支付渠道")
        self.recharge_amount_input = page.get_by_label("充值金额")
        self.create_recharge_order_button = page.get_by_role("button", name="创建充值订单")
        self.usdt_withdraw_submit_button = page.get_by_role("button", name="提交 USDT 提款")
        self.usdt_address_input = page.get_by_label("USDT 地址")
        self.withdraw_amount_input = page.get_by_label("提款金额")

    def open(self) -> None:
        """打开钱包页。"""
        self.goto("/wallet")
        self.page_title.wait_for(state="visible")

    def get_available_balance_text(self) -> str:
        """读取页面上「可用余额」展示文本。"""
        value = self.available_balance_tile.locator(".balance-value")
        return (value.text_content() or "").strip()

    def create_fiat_recharge_order(self, amount: float) -> None:
        """
        创建法币充值订单

        参数：
            amount：充值金额

        业务说明：
            选渠道 → 填金额 → 创建订单 → 跳转模拟支付页 /pay/mock
        """
        self.recharge_tab.click()
        self.fiat_recharge_tab.click()
        # 选择第一个可用支付渠道
        self.channel_select.click()
        self.page.get_by_role("option").first.click()
        amount_input = self.recharge_amount_input.locator("input").first
        amount_input.fill(str(amount))
        self.create_recharge_order_button.click()

    def submit_usdt_withdraw(self, address: str, amount: float) -> None:
        """
        提交 USDT 提款

        参数：
            address：链上地址
            amount：提款金额（USDT）
        """
        self.withdraw_tab.click()
        self.usdt_address_input.fill(address)
        amount_input = self.withdraw_amount_input.locator("input").first
        amount_input.fill(str(amount))
        self.usdt_withdraw_submit_button.click()
