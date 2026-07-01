"""
彩票模块 — LOT-003 包号 100 注
"""

import pytest

from pages.lottery_page import LotteryPage
from utils.db_util import DbUtil


def _generate_lines(count: int) -> list[str]:
    """生成不重复格式的测试号码行。"""
    lines = []
    for i in range(count):
        r = [(i % 28) + 1, (i % 28) + 2, (i % 28) + 3, (i % 28) + 4, (i % 28) + 5, (i % 28) + 6]
        b = (i % 16) + 1
        lines.append(
            ",".join(str(x).zfill(2) for x in r) + f"|{str(b).zfill(2)}"
        )
    return lines


@pytest.mark.lottery
def test_lot003_package_100(
    authenticated_page,
    lottery_page: LotteryPage,
    db: DbUtil,
    user_id: int,
):
    """用例编号：LOT-003 — 批量 100 注（耗时较长）。"""
    lines = _generate_lines(100)
    count_before = db.count_lottery_orders(user_id, 10)

    lottery_page.open()
    lottery_page.import_package_lines(lines)
    lottery_page.wait_for_success_message("包号投注完成")

    count_after = db.count_lottery_orders(user_id, 10)
    assert count_after - count_before == 100
