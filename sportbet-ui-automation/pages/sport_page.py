"""
体育赛事页面对象

作用：
    封装赛前/滚球下注、串关、投注单操作

对应页面：
    /sports

下注流程：
    登录
    ↓
    选择赛事（左侧列表）
    ↓
    选择盘口（中间赔率按钮 .odd-btn）
    ↓
    输入金额（右侧投注单）
    ↓
    提交下注
    ↓
    校验余额变化
    ↓
    校验注单记录

维护人：
    SportBet Automation
"""

from playwright.sync_api import Page

from pages.base_page import BasePage


class SportPage(BasePage):
    """
    体育赛事页面对象

    功能：
        - 筛选足球赛事
        - 选择比赛与赔率
        - 单关/串关下注
        - DEV 开球（滚球）
    """

    def __init__(self, page: Page) -> None:
        super().__init__(page)
        self.page_title = page.get_by_role("heading", name="体育赛事")
        # 左侧赛事列表项（SportsMatchItem 组件）
        self.match_items = page.locator(".sports-match-item")
        # 中间盘口赔率按钮
        self.odd_buttons = page.locator(".odd-btn")
        self.bet_slip_title = page.get_by_role("heading", name="投注单")
        # Element Plus el-radio-button：hidden input 会被 inner 遮挡，点可见文本区域
        self.single_mode_button = page.locator(".bet-slip .el-radio-button").filter(has_text="单关")
        self.parlay_mode_button = page.locator(".bet-slip .el-radio-button").filter(has_text="串关")
        # 投注金额限定在右侧投注单内，避免页面其他表单项干扰
        self.stake_input = page.locator(".bet-slip .slip-form").get_by_label("投注金额")
        self.confirm_bet_button = page.locator(".bet-slip").get_by_role("button", name="确认下注")
        self.confirm_parlay_button = page.locator(".bet-slip").get_by_role("button", name="确认串关")
        self.clear_button = page.locator(".bet-slip").get_by_role("button", name="清空")
        self.empty_slip_text = page.get_by_text("请选择盘口")
        # 左侧筛选区容器（MatchListPanel.vue）
        self.match_list_panel = page.locator(".match-list-panel")
        # Element Plus el-select 的 placeholder 常无法被 get_by_placeholder 识别
        # 使用 panel-filters 内第一个/第二个 el-select 更稳定
        self.sport_type_select = self.match_list_panel.locator(".panel-filters .el-select").nth(0)
        self.match_status_select = self.match_list_panel.locator(".panel-filters .el-select").nth(1)
        # DEV 比赛模拟器「开球」按钮（仅开发环境可见）
        self.kickoff_button = page.get_by_role("button", name="开球")

    def open(self) -> None:
        """进入体育页并等待标题与左侧赛事面板渲染完成。"""
        self.goto("/sports")
        self.page_title.wait_for(state="visible")
        # 等待左侧列表区域出现，避免筛选器尚未挂载就点击
        self.match_list_panel.wait_for(state="visible", timeout=15000)

    def select_football_filter(self) -> None:
        """
        筛选体育类型为足球

        说明：
            Element Plus 下拉选项渲染在 body 下的 popper 中，
            需用 page 级 get_by_role('option') 而非 panel 内部查找
        """
        self.match_list_panel.wait_for(state="visible", timeout=15000)
        # 点击第一个下拉（体育类型）
        self.sport_type_select.click()
        # 等待下拉选项出现在 DOM（挂载到 body 的 el-popper）
        football_option = self.page.get_by_role("option", name="足球")
        football_option.wait_for(state="visible", timeout=5000)
        football_option.click()
        # 筛选会触发列表重新请求，等待列表刷新完成
        self.page.wait_for_timeout(500)

    def _wait_for_odds_ready(self, timeout: int = 20000) -> None:
        """
        等待中间赔率面板加载完成

        说明：
            选中赛事后会请求 /api/sportsbook/odds/{matchId}，
            OddsBoard 在 v-loading 期间不会出现 .odd-btn
        """
        odds_content = self.page.locator(".odds-board .odds-content")
        odds_content.wait_for(state="visible", timeout=timeout)
        # Element Plus 切换赛事时 leave/enter 动画会短暂并存两个 mask；
        # 对多元素 locator 直接 wait_for 会触发 strict mode violation
        self.page.wait_for_function(
            """() => !Array.from(
                document.querySelectorAll('.odds-board .odds-content .el-loading-mask')
            ).some(m => m.checkVisibility())""",
            timeout=timeout,
        )
        # 等待至少一个赔率按钮可见；若只有空状态则给出明确错误
        try:
            self.odd_buttons.first.wait_for(state="visible", timeout=timeout)
        except Exception:
            empty = self.page.locator(".odds-board .el-empty")
            if empty.count() > 0 and empty.first.is_visible():
                hint = empty.first.text_content() or "暂无盘口"
                raise AssertionError(
                    f"赔率面板无可用盘口：{hint}。"
                    "请检查 /api/sportsbook/odds 是否返回 code=0，"
                    "或执行 db.sanitize_sports_odds() / seed-smoke-data.sql"
                ) from None
            raise

    def select_first_match(self) -> None:
        """选择列表第一场赛事（依赖种子数据有足球比赛）。"""
        self.match_items.first.wait_for(state="visible", timeout=15000)
        self.match_items.first.click()
        self._wait_for_odds_ready()

    def select_match_by_teams(self, home: str, away: str) -> None:
        """
        按主客队名称选择比赛

        参数：
            home：主队名
            away：客队名
        """
        item = self.match_items.filter(has_text=home).filter(has_text=away).first
        item.wait_for(state="visible", timeout=15000)
        item.click()
        self._wait_for_odds_ready()

    def select_first_available_odd(self) -> None:
        """点击第一个可用赔率，将选项加入投注单。"""
        # 确保赔率已加载（select_match 已等待，此处双保险）
        self._wait_for_odds_ready()
        self.odd_buttons.first.click()

    def set_stake(self, amount: float) -> None:
        """
        设置投注金额

        说明：
            须先选中盘口，投注单表单 .slip-form 才会显示
        """
        slip_form = self.page.locator(".bet-slip .slip-form")
        slip_form.wait_for(state="visible", timeout=10000)
        # el-input-number 内部 input 无稳定 label 关联，直接定位组件内 input
        input_el = slip_form.locator(".el-input-number input").first
        input_el.click()
        input_el.fill(str(amount))

    def place_single_bet(self, stake: float = 10) -> None:
        """
        单关下注一站式操作

        参数：
            stake：投注金额，最低 10
        """
        # 默认已是单关时可不点；点一次确保模式正确
        if self.single_mode_button.count() > 0:
            self.single_mode_button.click()
        self.set_stake(stake)
        self.confirm_bet_button.click()

    def switch_to_parlay(self) -> None:
        """切换到串关模式，需至少选 2 场不同比赛盘口。"""
        self.parlay_mode_button.click()

    def select_odds(self, count: int) -> None:
        """连续点击多个赔率（串关场景，同页多场需切换比赛）。"""
        total = self.odd_buttons.count()
        pick = min(count, total)
        for i in range(pick):
            self.odd_buttons.nth(i).click()

    def kickoff_via_dev_panel(self) -> None:
        """
        通过 DEV 面板开球

        业务说明：
            将赛前赛事变为进行中，才能测试滚球盘口
        """
        self.kickoff_button.click()
