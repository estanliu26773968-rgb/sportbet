# -*- coding: utf-8 -*-
"""Generate styled resume PDF from HTML template."""

import subprocess
import tempfile
from pathlib import Path

OUTPUT = Path(r"C:\Users\estan\Desktop\简历 5.30.pdf")
HTML_TMP = Path(r"d:\sport\resume_template.html")

HTML = r"""<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<style>
  @page { size: A4; margin: 0; }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
    font-size: 7.8pt;
    color: #444;
    line-height: 1.42;
    width: 210mm;
    height: 297mm;
    overflow: hidden;
    position: relative;
  }

  /* ── top bar ── */
  .top-bar {
    display: flex;
    height: 11mm;
    width: 100%;
  }
  .top-bar .gray-block { width: 62mm; background: #e8e8e8; }
  .top-bar .stripes { display: flex; height: 100%; }
  .top-bar .stripe { width: 3.5mm; height: 100%; transform: skewX(-12deg); margin-right: -0.8mm; }
  .top-bar .s-blue  { background: #a8b8c8; }
  .top-bar .s-gold  { background: #c4a265; }
  .top-bar .s-navy  { background: #1e2d4a; }
  .top-bar .navy-block { flex: 1; background: #1e2d4a; }

  /* ── layout ── */
  .page-body {
    display: flex;
    height: calc(297mm - 11mm - 5.5mm);
    padding-bottom: 0;
    overflow: hidden;
  }

  /* ── sidebar ── */
  .sidebar {
    width: 62mm;
    background: #f5f5f5;
    padding: 0 4mm 4mm 4mm;
    flex-shrink: 0;
  }
  .photo {
    width: 28mm;
    height: 28mm;
    background: #ddd;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22pt;
    font-weight: bold;
    color: #888;
    margin: -8mm 0 6mm 2mm;
    position: relative;
    z-index: 2;
  }
  .side-section { margin-bottom: 5mm; }
  .side-section h3 {
    font-size: 8.5pt;
    font-weight: bold;
    color: #222;
    text-transform: uppercase;
    letter-spacing: 0.5px;
    margin-bottom: 3mm;
  }
  .contact-item {
    display: flex;
    align-items: flex-start;
    gap: 2mm;
    margin-bottom: 2mm;
    font-size: 7.5pt;
    color: #666;
  }
  .contact-item .icon { font-size: 8pt; color: #222; flex-shrink: 0; width: 4mm; }
  .edu-entry { margin-bottom: 3mm; font-size: 7.5pt; color: #666; }
  .edu-entry .year { color: #666; margin-bottom: 1mm; }
  .edu-entry .school { font-weight: bold; color: #222; font-size: 7.5pt; }
  .skills li {
    list-style: none;
    font-size: 7.5pt;
    color: #666;
    margin-bottom: 1.5mm;
    padding-left: 3mm;
    position: relative;
  }
  .skills li::before {
    content: "■";
    position: absolute;
    left: 0;
    font-size: 5pt;
    top: 1px;
    color: #888;
  }

  /* ── main ── */
  .main {
    flex: 1;
    padding: 2mm 7mm 4mm 5mm;
  }
  .header-name {
    font-size: 22pt;
    font-weight: bold;
    color: #222;
    letter-spacing: 1px;
    text-transform: uppercase;
  }
  .header-title {
    font-size: 10pt;
    color: #888;
    letter-spacing: 2px;
    text-transform: uppercase;
    margin-top: 1mm;
  }
  .gold-line {
    width: 28mm;
    height: 1.5pt;
    background: #c4a265;
    margin: 3mm 0 5mm 0;
  }

  /* ── sections ── */
  .section { margin-bottom: 3mm; }
  .section-title {
    font-size: 8.5pt;
    font-weight: bold;
    color: #222;
    text-transform: uppercase;
    letter-spacing: 0.5px;
    border-bottom: 0.5pt solid #ccc;
    padding-bottom: 1.5mm;
    margin-bottom: 3mm;
  }
  .section p { margin-bottom: 2mm; font-size: 8pt; color: #555; text-align: justify; }

  /* ── jobs ── */
  .job { margin-bottom: 3mm; }
  .job-header {
    display: flex;
    justify-content: space-between;
    align-items: baseline;
    margin-bottom: 1mm;
  }
  .job-header .company { font-weight: bold; color: #222; font-size: 8.5pt; }
  .job-header .period { font-size: 7.5pt; color: #888; white-space: nowrap; }
  .job-project { font-style: italic; font-size: 7.5pt; color: #777; margin-bottom: 2mm; }
  .job-label { font-weight: bold; color: #222; font-size: 8pt; margin: 2mm 0 1mm 0; }
  .job ul { padding-left: 4mm; }
  .job li { font-size: 7.5pt; color: #555; margin-bottom: 0.6mm; text-align: justify; }

  /* ── footer ── */
  .footer-bar {
    position: fixed;
    bottom: 0; left: 0; right: 0;
    height: 5.5mm;
    background: #1e2d4a;
  }
</style>
</head>
<body>

<div class="top-bar">
  <div class="gray-block"></div>
  <div class="stripes">
    <div class="stripe s-blue"></div>
    <div class="stripe s-gold"></div>
    <div class="stripe s-navy"></div>
  </div>
  <div class="navy-block"></div>
</div>

<div class="page-body">
  <aside class="sidebar">
    <div class="photo">A</div>

    <div class="side-section">
      <h3>联系方式</h3>
      <div class="contact-item"><span class="icon">✉</span><span>liuarthur66@gmail.com</span></div>
      <div class="contact-item"><span class="icon">♂</span><span>男 / 34 岁</span></div>
      <div class="contact-item"><span class="icon">🎓</span><span>本科</span></div>
    </div>

    <div class="side-section">
      <h3>教育背景</h3>
      <div class="edu-entry">
        <div class="school">本科</div>
      </div>
    </div>

    <div class="side-section">
      <h3>技能</h3>
      <ul class="skills">
        <li>功能 / 接口 / 回归测试</li>
        <li>Charles / Postman / JMeter</li>
        <li>Linux / Docker 部署运维</li>
        <li>MySQL 数据查询与校验</li>
        <li>Python / Pytest 自动化</li>
        <li>Git / Jenkins CI/CD</li>
        <li>禅道缺陷管理</li>
      </ul>
    </div>
  </aside>

  <main class="main">
    <div class="header-name">Arthur</div>
    <div class="header-title">软件测试工程师</div>
    <div class="gold-line"></div>

    <div class="section">
      <div class="section-title">个人简介</div>
      <p>6年软件测试经验，具备体育竞猜、彩票系统及数字资产交易平台测试经验。能独立完成功能测试、接口测试及版本回归工作，熟悉测试计划、测试用例设计、Bug 跟踪及测试报告输出流程；熟悉 Charles 抓包工具，能配合 Postman、JMeter 等工具进行接口测试及问题排查；熟悉 Linux、Docker 常用命令及操作，能进行日志查看、服务状态排查及环境部署；熟悉 MySQL 常用查询语句，进行数据查询与校验；熟悉 Python 语言，可完成常用接口的自动化回归测试。</p>
    </div>

    <div class="section">
      <div class="section-title">工作经历</div>

      <div class="job">
        <div class="job-header">
          <span class="company">科技有限公司</span>
          <span class="period">2021.03 – 2025.10</span>
        </div>
        <div class="job-project">ADX 数字资产交易平台</div>
        <div class="job-label">项目介绍</div>
        <p>ADX 系统基于 B/S 架构的高并发数字资产交易系统，核心提供币币交易、合约交易及法币交易服务。系统支撑 7×24 小时高频业务，保障资金流转的实时性、合规性与资产安全性。</p>
        <div class="job-label">工作职责</div>
        <ul>
          <li>负责合约交易（U 本位 / 币本位合约）的功能测试与接口测试，覆盖开仓、平仓、市价单、限价单、撤单、杠杆调整及资金费率结算等核心业务场景；重点验证下单、撤单、部分成交等场景下的订单状态变化，以及用户余额、持仓数据是否正确。</li>
          <li>使用 Postman 对后端 API 进行接口测试，验证接口参数、返回结果及业务逻辑；测试过程中使用 MySQL 对订单状态、手续费扣除、冻结余额、用户持仓及资金流水等核心数据进行校验，确保资金数据一致性。</li>
          <li>基于 Pytest 编写接口自动化测试脚本，对下单、撤单、资产查询等核心接口进行自动化回归测试，覆盖市价单、限价单、异常参数校验及 Token 权限校验等场景；结合 Allure 生成测试报告，提高版本回归效率。</li>
          <li>使用禅道提交并跟踪 Bug，协同开发及产品定位问题并推进修复；参与版本提测、回归测试及上线验证，保障版本按计划交付。</li>
          <li>参与团队测试任务安排及模块协作，负责合约交易模块，同时配合币币交易、账户划转及资金对账等业务测试，保障核心交易链路稳定运行。</li>
        </ul>
        <div class="job-label">项目成果</div>
        <p>负责合约交易系统的核心测试，限价/市价委托、强平引擎及资金结算三个模块。对订单生命周期的各种异常边界进行逆向用例设计；验证逐仓/全仓模式下的动态保证金扣减，以及极端行情下强平引擎的触发阈值。曾发现币对下架场景下用户仍存在持仓及盘口挂单数据、系统未及时触发对应仓位平仓逻辑的问题，协助开发完成回归验证，避免下架后出现异常持仓情况。</p>
      </div>

      <div class="job">
        <div class="job-header">
          <span class="company">XX 网络技术有限公司</span>
          <span class="period">2019.09 – 2021.01</span>
        </div>
        <div class="job-project">综合体育竞猜与彩票平台</div>
        <div class="job-label">项目介绍</div>
        <p>体育彩票综合平台，包含足球、篮球等体育赛事投注，以及彩票、追号、派奖等业务功能。涉及实时赔率展示、滚球盘口刷新、注单结算、钱包充值提现等。</p>
        <div class="job-label">工作职责</div>
        <ul>
          <li>负责体育赛事投注（赛前/滚球）、彩票（开奖/派奖/追号）及资金管理等业务模块测试，参与需求评审、测试用例设计、功能测试及版本回归工作。</li>
          <li>使用 Charles、Postman 进行接口调试与数据抓包分析，验证赔率展示、第三方赛事数据同步、注单结算等业务逻辑的正确性。</li>
          <li>负责用户角色及代理层级相关业务测试，验证不同角色在投注、数据查看、佣金结算及权限控制等场景下的业务逻辑正确性。</li>
          <li>负责运营活动相关功能测试，验证活动报名、奖励发放、流水稽核及提款审核等业务流程。</li>
          <li>针对弱网环境、重复提交、多端并发登录、接口超时及第三方数据异常等场景开展测试，验证系统稳定性及容错机制。</li>
          <li>使用禅道跟踪缺陷生命周期，协同开发及产品定位问题，完成版本回归测试及上线验收工作。</li>
        </ul>
      </div>
    </div>
  </main>
</div>

<div class="footer-bar"></div>
</body>
</html>
"""


def html_to_pdf(html_path: Path, pdf_path: Path) -> None:
    """Convert HTML to PDF using Microsoft Edge headless."""
    edge_paths = [
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    ]
    browser = next((p for p in edge_paths if Path(p).exists()), None)
    if not browser:
        raise RuntimeError("未找到 Edge 或 Chrome 浏览器，无法生成 PDF")

    html_uri = html_path.resolve().as_uri()
    cmd = [
        browser,
        "--headless=new",
        "--disable-gpu",
        "--no-sandbox",
        f"--print-to-pdf={pdf_path.resolve()}",
        "--print-to-pdf-no-header",
        html_uri,
    ]
    result = subprocess.run(cmd, capture_output=True, timeout=30)
    if result.returncode != 0 or not pdf_path.exists():
        raise RuntimeError(f"PDF 生成失败: {result.stderr or result.stdout}")


def main():
    HTML_TMP.write_text(HTML, encoding="utf-8")
    html_to_pdf(HTML_TMP, OUTPUT)
    print(f"PDF 已保存: {OUTPUT}")


if __name__ == "__main__":
    main()
