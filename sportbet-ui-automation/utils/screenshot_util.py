"""
截图与失败产物工具

作用：
    用例失败时保存截图、控制台与网络日志，便于复盘。

设计思路：
    Playwright 自带 trace/video 由 conftest 配置；
    本模块补充业务侧截图与文本日志归档。

维护人：
    SportBet Automation
"""

import re
from datetime import datetime
from pathlib import Path

from playwright.sync_api import Page

from utils.config import config
from utils.logger import logger

SCREENSHOT_DIR = Path(__file__).resolve().parent.parent / "screenshots"
FAILURE_LOG_DIR = Path(__file__).resolve().parent.parent / "reports" / "failure-logs"


def _safe_name(name: str) -> str:
    """将用例名转为安全文件名（去除特殊字符）。"""
    return re.sub(r"[^\w\-]+", "_", name)[:80]


def capture_screenshot(page: Page, test_name: str) -> str | None:
    """
    保存当前页面截图

    参数：
        page：Playwright 页面对象
        test_name：用例名称，用于生成文件名

    返回：
        截图绝对路径；失败时返回 None
    """
    if not config.screenshot_on_failure:
        return None
    SCREENSHOT_DIR.mkdir(parents=True, exist_ok=True)
    timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    path = SCREENSHOT_DIR / f"{_safe_name(test_name)}_{timestamp}.png"
    try:
        # full_page=True 可截取整页，便于查看 Element Plus 弹层
        page.screenshot(path=str(path), full_page=True)
        logger.info("失败截图已保存: %s", path)
        return str(path)
    except Exception as exc:
        logger.warning("截图失败: %s", exc)
        return None


def save_failure_logs(test_name: str, console_logs: list[str], network_logs: list[str]) -> None:
    """
    保存控制台与网络请求日志

    参数：
        test_name：用例名
        console_logs：浏览器 console 收集列表
        network_logs：API 请求摘要列表
    """
    log_dir = FAILURE_LOG_DIR / _safe_name(test_name)
    log_dir.mkdir(parents=True, exist_ok=True)
    # 写入控制台日志
    (log_dir / "console.log").write_text("\n".join(console_logs), encoding="utf-8")
    # 写入网络日志
    (log_dir / "network.log").write_text("\n".join(network_logs), encoding="utf-8")
