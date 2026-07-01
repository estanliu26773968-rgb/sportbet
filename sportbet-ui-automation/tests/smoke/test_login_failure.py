"""
冒烟用例 — 登录失败
"""

import pytest

from utils.config import config
from pages.login_page import LoginPage


@pytest.mark.smoke
def test_login_failure(login_page: LoginPage, page):
    """
    用例名称：登录失败

    用例编号：P0-002

    测试目的：
        错误密码不应进入系统

    预期结果：
        出现错误提示，仍停留在 /login
    """
    login_page.open()
    # 故意使用错误密码
    login_page.login(config.test_account, "WrongPassword999!")
    login_page.wait_for_error_message()
    assert "/login" in page.url
    assert login_page.title.is_visible()
