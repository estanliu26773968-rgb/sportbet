"""
冒烟用例 — 退出登录
"""

import pytest

from pages.profile_page import ProfilePage


@pytest.mark.smoke
def test_logout(authenticated_page, profile_page: ProfilePage, page):
    """
    用例名称：退出登录

    用例编号：P0-003

    测试目的：
        个人中心退出后应回到登录页
    """
    profile_page.open()
    profile_page.logout()
    profile_page.wait_for_success_message("已退出登录")
    assert "/login" in page.url
