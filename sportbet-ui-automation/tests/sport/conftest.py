"""
体育模块测试公共 Fixture

作用：
    体育用例执行前修复 odds_info 脏数据，确保 getOdds API 与页面赔率可加载
"""

import pytest

from utils.db_util import DbUtil


@pytest.fixture(autouse=True)
def sanitize_sports_odds(db: DbUtil) -> None:
    """
    每个体育用例前自动清理非法盘口

    说明：
        若后端 /sportsbook/odds 返回 9999，页面不会出现 .odd-btn，
        与 Locator 无关，需先保证数据合法
    """
    db.sanitize_sports_odds()
