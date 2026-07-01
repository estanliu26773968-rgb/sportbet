"""
环境配置模块

作用：
    从 .env 文件加载运行环境变量，供 conftest、API、数据库统一读取。

设计思路：
    使用 python-dotenv 避免在代码中硬编码 URL、账号、数据库密码；
    通过 ENV 变量切换 dev/test/uat 多环境。

维护人：
    SportBet Automation
"""

import os
from pathlib import Path

from dotenv import load_dotenv

# 项目根目录（sportbet-ui-automation）
ROOT_DIR = Path(__file__).resolve().parent.parent

# 先加载环境专属配置，再加载 .env 默认值（后者不覆盖已存在的变量）
_env_name = os.getenv("ENV", "dev")
load_dotenv(ROOT_DIR / f".env.{_env_name}", override=False)
load_dotenv(ROOT_DIR / ".env", override=False)


class Config:
    """
    运行配置对象

    功能：
        集中管理 BASE_URL、API、数据库、Playwright 行为开关
    """

    env_name: str = os.getenv("ENV", "dev")
    base_url: str = os.getenv("BASE_URL", "http://127.0.0.1:3000")
    api_base_url: str = os.getenv("API_BASE_URL", "http://localhost:8080/api")
    test_account: str = os.getenv("TEST_ACCOUNT", "jmuser11")
    test_password: str = os.getenv("TEST_PASSWORD", "Abc12345")

    db_host: str = os.getenv("DB_HOST", "localhost")
    db_port: int = int(os.getenv("DB_PORT", "3308"))
    db_user: str = os.getenv("DB_USER", "sportbet")
    db_password: str = os.getenv("DB_PASSWORD", "sportbet123")
    db_name: str = os.getenv("DB_NAME", "sportbet")

    headless: bool = os.getenv("HEADLESS", "true").lower() != "false"
    slow_mo: int = int(os.getenv("SLOW_MO", "0"))
    timeout_ms: int = int(os.getenv("TIMEOUT", "30000"))
    screenshot_on_failure: bool = os.getenv("SCREENSHOT_ON_FAILURE", "true").lower() == "true"
    video_on_failure: bool = os.getenv("VIDEO_ON_FAILURE", "true").lower() == "true"
    trace_on_failure: bool = os.getenv("TRACE_ON_FAILURE", "true").lower() == "true"


# 全局单例，测试与工具类直接 import config 使用
config = Config()
