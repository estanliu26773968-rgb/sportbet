"""
登录页面对象

作用：
    封装登录页面所有元素和操作方法

对应页面：
    /login

元素来源：
    sportbet-web/src/views/auth/Login.vue
    Locator：getByLabel / getByRole（禁止 XPath）

维护人：
    SportBet Automation
"""

from playwright.sync_api import Page

from pages.base_page import BasePage


class LoginPage(BasePage):
    """
    登录页面对象

    功能：
        - 输入账号
        - 输入密码
        - 点击登录
        - 跳转注册页
    """

    def __init__(self, page: Page) -> None:
        super().__init__(page)
        # 账号输入框 — Element Plus label「账号」映射为 accessible name
        self.account_input = page.get_by_label("账号")
        # 密码输入框
        self.password_input = page.get_by_label("密码")
        # 登录提交按钮
        self.login_button = page.get_by_role("button", name="登录")
        # 底部「立即注册」链接
        self.register_link = page.get_by_role("link", name="立即注册")
        # 页面标题 h2「登录」
        self.title = page.get_by_role("heading", name="登录")

    def open(self) -> None:
        """打开登录页并等待标题出现，确认路由加载完成。"""
        self.goto("/login")
        # 等待标题可见，防止表单尚未渲染
        self.title.wait_for(state="visible")

    def login(self, username: str, password: str) -> None:
        """
        登录系统

        参数：
            username：登录账号（用户名/手机/邮箱）
            password：登录密码

        业务说明：
            输入账号密码后点击登录按钮，成功则跳转首页
        """
        # 输入账号
        self.account_input.fill(username)
        # 输入密码
        self.password_input.fill(password)
        # 点击登录按钮
        self.login_button.click()
