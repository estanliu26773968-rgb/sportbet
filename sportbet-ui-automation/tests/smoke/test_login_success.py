"""
冒烟用例 — 登录成功

用例编号：P0-001 / UI-001
"""

import pytest

from utils.assertions import expect_api_success
from utils.api_util import ApiUtil
from utils.config import config
from utils.db_util import DbUtil
from pages.home_page import HomePage
from pages.login_page import LoginPage


@pytest.mark.smoke
def test_login_success(
    login_page: LoginPage,
    home_page: HomePage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
    page,
):
    """
    用例名称：登录成功

    用例编号：P0-001

    测试目的：
        验证用户使用正确账号密码可以成功登录

    预期结果：
        成功进入首页
        API 余额与数据库余额可查且非负
    """
    # 打开登录页
    login_page.open()
    # 输入账号密码并登录
    login_page.login(config.test_account, config.test_password)
    # 等待「登录成功」绿色提示
    login_page.wait_for_success_message("登录成功")
    # 首页欢迎语出现，表示路由跳转成功
    home_page.welcome_heading.wait_for(state="visible")

    # 从页面同步 token，避免重复 API 登录
    api_client.sync_token_from_page(page)
    balance_body = api_client.get_balance(user_id)
    data = expect_api_success(balance_body)
    assert data["availableBalance"] >= 0

    # 查询用户余额 — 用于验证账号在库中且钱包账户存在
    db_balance = db.get_wallet_balance(user_id)
    assert db_balance["available"] >= 0
