"""
彩票中心页面对象

作用：
    封装双色球单式投注、包号粘贴导入

对应页面：
    /lottery

维护人：
    SportBet Automation
"""

from playwright.sync_api import Page

from pages.base_page import BasePage


class LotteryPage(BasePage):
    """
    彩票页面对象

    功能：
        - 普通投注选号
        - 包号批量导入
        - 读取预览可导入数量
    """

    def __init__(self, page: Page) -> None:
        super().__init__(page)
        self.page_title = page.get_by_role("heading", name="彩票中心")
        self.normal_bet_tab = page.get_by_role("tab", name="普通投注")
        self.package_bet_tab = page.get_by_role("tab", name="包号投注")
        self.chase_bet_tab = page.get_by_role("tab", name="追号投注")
        self.bet_count_input = page.get_by_label("注数")
        self.multiple_input = page.get_by_label("倍数")
        self.confirm_bet_button = page.get_by_role("button", name="确认投注")
        self.open_package_import_button = page.get_by_role("button", name="打开包号粘贴导入")
        self.orders_link = page.get_by_role("link", name="查看我的彩票注单")
        self.red_ball_buttons = page.locator(".ball--red")
        self.blue_ball_buttons = page.locator(".ball--blue")

    def open(self) -> None:
        """打开彩票中心。"""
        self.goto("/lottery")
        self.page_title.wait_for(state="visible")

    def select_default_numbers(self) -> None:
        """
        选择默认 6 红 + 1 蓝（测试用固定号码）

        业务说明：
            双色球需选满 6 个红球和 1 个蓝球才能提交
        """
        reds = [1, 5, 12, 18, 25, 33]
        for n in reds:
            # 必须在红球区域内点击，避免与蓝球数字重复误点
            self.red_ball_buttons.filter(has_text=str(n).zfill(2)).click()
        # 蓝球 08
        self.blue_ball_buttons.filter(has_text="08").click()
        # 选号预览区域出现，表示号码合法
        self.page.locator(".picker-preview").wait_for(state="visible")

    def place_single_bet(self) -> None:
        """
        单式投注流程

        普通投注 Tab → 选号 → 确认投注
        """
        self.normal_bet_tab.click()
        self.select_default_numbers()
        self.confirm_bet_button.click()

    def open_package_dialog(self) -> None:
        """打开包号粘贴导入弹窗。"""
        self.package_bet_tab.click()
        self.open_package_import_button.click()
        self.page.get_by_role("dialog", name="包号粘贴导入").wait_for(state="visible")

    def import_package_lines(self, lines: list[str], multiple: int = 1) -> None:
        """
        包号导入并提交

        参数：
            lines：每行一注，格式 01,05,12,18,25,33|08
            multiple：倍数
        """
        self.open_package_dialog()
        dialog = self.page.get_by_role("dialog", name="包号粘贴导入")
        # 必须使用「正确解析」模式，buggy 模式禁止提交
        dialog.get_by_role("radio", name="正确解析").click()
        # 粘贴多行号码
        dialog.locator("textarea").fill("\n".join(lines))
        if multiple != 1:
            mult_input = dialog.get_by_label("倍数").locator("input").first
            mult_input.fill(str(multiple))
        # 按钮文案含可导入注数
        dialog.get_by_role("button", name="导入并投注").click()

    def get_package_preview_unique_count(self) -> int:
        """
        读取弹窗内「可导入 N」数量

        校验目的：
            LOT-007 预览数量与粘贴行数一致
        """
        dialog = self.page.get_by_role("dialog", name="包号粘贴导入")
        tag = dialog.get_by_text("可导入").first
        text = tag.text_content() or ""
        import re

        match = re.search(r"可导入\s*(\d+)", text)
        return int(match.group(1)) if match else 0
