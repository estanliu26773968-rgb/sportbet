"""
注单记录页面对象

作用：
    封装体育/娱乐场/彩票注单 Tab 与列表查询

对应页面：
    /orders

维护人：
    SportBet Automation
"""

from playwright.sync_api import Page

from pages.base_page import BasePage


class OrdersPage(BasePage):
    """
    注单记录页面对象

    功能：
        - 切换注单类型 Tab
        - 判断列表是否有数据
        - 读取首行订单号
    """

    def __init__(self, page: Page) -> None:
        super().__init__(page)
        self.page_title = page.get_by_role("heading", name="注单记录")
        self.sports_tab = page.get_by_role("tab", name="体育注单")
        self.casino_tab = page.get_by_role("tab", name="娱乐场注单")
        self.lottery_tab = page.get_by_role("tab", name="彩票注单")
        self.order_table = page.locator(".el-table__body")
        self.status_filter = page.get_by_placeholder("订单状态")

    def open(self, tab: str | None = None) -> None:
        """
        打开注单页

        参数：
            tab：可选 sports | casino | lottery，对应 query tab=
        """
        query = f"?tab={tab}" if tab else ""
        self.goto(f"/orders{query}")
        self.page_title.wait_for(state="visible")
        if tab == "lottery":
            self.lottery_tab.click()
        elif tab == "sports":
            self.sports_tab.click()
        elif tab == "casino":
            self.casino_tab.click()

    def get_first_order_no(self) -> str | None:
        """
        获取表格第一行订单号（通常在第一列）

        说明：
            等待表格行可见，避免异步加载未完成
        """
        first_row = self.order_table.locator("tr").first
        first_row.wait_for(state="visible", timeout=15000)
        cells = first_row.locator("td")
        text = cells.first.text_content()
        return (text or "").strip() or None

    def has_order_rows(self) -> bool:
        """判断注单表格是否有数据行。"""
        return self.order_table.locator("tr").count() > 0
