"""
日志模块

作用：
    为框架提供统一日志输出，便于本地调试与 CI 排查。

维护人：
    SportBet Automation
"""

import logging
import sys
from pathlib import Path

# 日志目录：与 reports 同级，便于归档
LOG_DIR = Path(__file__).resolve().parent.parent / "reports"
LOG_DIR.mkdir(parents=True, exist_ok=True)

# 配置根日志器：同时输出到控制台和文件
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s - %(message)s",
    handlers=[
        logging.StreamHandler(sys.stdout),
        logging.FileHandler(LOG_DIR / "test_run.log", encoding="utf-8"),
    ],
)

logger = logging.getLogger("sportbet.ui")
