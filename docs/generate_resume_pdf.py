# -*- coding: utf-8 -*-
"""从 简历 6.25.docx 逐字读取正文，按 简历.pdf 版式导出 PDF（不润色、不改写）。"""

from __future__ import annotations

import html
import os
import re
from pathlib import Path

DOCS = Path(__file__).resolve().parent


def normalize_text(text: str) -> str:
    """清理多余空白、统一中英文标点，不改变语义。"""
    if not text:
        return text

    text = text.replace("\xa0", "").replace("\u200b", "").replace("\u3000", "")
    text = text.strip()
    text = re.sub(r"[ \t]+", " ", text)
    text = text.replace("–", "-").replace("—", "-")

    # 标签与标题标点
    text = re.sub(r"项目介绍\s*:\s*", "项目介绍：", text)
    text = re.sub(r"项目名称\s*:\s*", "项目名称：", text)
    text = re.sub(r"工作内容\s*:\s*", "工作内容：", text)

    # 中英文混排：英文逗号改顿号/中文逗号
    pairs = [
        (r"博彩平台,\s*CEX", "博彩平台、CEX"),
        (r"测试经验,熟悉", "测试经验，熟悉"),
        (r"业务流程,能", "业务流程，能"),
        (r"测试工作，熟练", "测试工作；熟练"),
        (r"项目任务,可", "项目任务，可"),
        (r"Fiddler/Charles进行", "Fiddler/Charles 进行"),
        (r"Charles进行", "Charles 进行"),
        (r"熟悉Postman", "熟悉 Postman"),
        (r"Postman,Jmeter", "Postman、JMeter"),
        (r"Postman、jmeter", "Postman、JMeter"),
        (r"Jmeter", "JMeter"),
        (r"熟悉MySQL", "熟悉 MySQL"),
        (r"查询语句,完成", "查询语句，完成"),
        (r"系统日志,维护", "系统日志，维护"),
        (r"接口,UI", "接口、UI"),
        (r"是否正确,\s*确保", "是否正确，确保"),
        (r"Bug 跟踪", "Bug 跟踪"),
        (r"7×24", "7×24"),
        (r"彩票\s+模块", "彩票模块"),
        (r"负责\s+钱包", "负责钱包"),
        (r"针对\s+弱网", "针对弱网"),
        (r"异常数据\s+等", "异常数据等"),
        (r"一致性\s+核对", "一致性核对"),
        (r"跟进Bug", "跟进 Bug"),
        (r"BI系统", "BI 系统"),
        (r"JMeter 具备", "JMeter，具备"),
    ]
    for pattern, repl in pairs:
        text = re.sub(pattern, repl, text)

    # 英文与中文之间补空格
    text = re.sub(
        r"(JMeter|MySQL|Linux|Python|CEX|Postman|Bug|Fiddler|Charles|UI|AI|LLM)(?=[\u4e00-\u9fff])",
        r"\1 ",
        text,
    )
    text = re.sub(
        r"(?<=[\u4e00-\u9fff])(JMeter|MySQL|Linux|Python|CEX|Postman)",
        r" \1",
        text,
    )

    # 中文语境下的英文逗号 → 中文逗号
    text = re.sub(r"(?<=[\u4e00-\u9fff]),(?=[\u4e00-\u9fff])", "，", text)
    # 去除中文之间的多余空格
    text = re.sub(r"(?<=[\u4e00-\u9fff]) +(?=[\u4e00-\u9fff])", "", text)
    # 分号结尾统一
    text = re.sub(r"；\s*$", "。", text) if text.endswith("；") else text
    # 去除行尾标点前多余空格
    text = re.sub(r"\s+([，。；：、])", r"\1", text)
    text = re.sub(r"([，。；：])\s+", r"\1", text)
    # 去除末尾多余空格与孤立标点
    text = text.rstrip(" ；")
    if len(text) > 20 and text[-1] not in "。！？；.!?":
        if re.search(r"[\u4e00-\u9fff]$", text):
            text += "。"

    return text.strip()


def strip_duty_prefix(text: str) -> str:
    """工作内容去掉 '1.' 前缀，由有序列表渲染编号。"""
    return normalize_text(re.sub(r"^\d+\.\s*", "", text.strip()))


def find_docx() -> Path:
    candidates = [
        DOCS / f for f in os.listdir(DOCS) if f.endswith(".docx") and "6.25" in f
    ]
    preferred = [p for p in candidates if "改" in p.name]
    if preferred:
        return preferred[0]
    if candidates:
        return candidates[0]
    raise FileNotFoundError("未找到 简历 6.25.docx")


def load_paragraphs(path: Path) -> list[str]:
    from docx import Document

    doc = Document(str(path))
    return [normalize_text(p.text) for p in doc.paragraphs if p.text and p.text.strip()]


def parse_docx(paragraphs: list[str]) -> dict:
    """按 docx 段落结构解析，保留原文。"""
    data: dict = {
        "name": "",
        "email": "",
        "gender": "",
        "age": "",
        "education": "",
        "country": "中国",
        "skills": [],
        "jobs": [],
    }

    i = 0
    while i < len(paragraphs):
        line = paragraphs[i].strip()
        if line.startswith("姓名"):
            data["name"] = normalize_text(line.split(":", 1)[1])
        elif line.startswith("性别"):
            data["gender"] = normalize_text(line.split(":", 1)[1])
        elif line.startswith("年龄"):
            data["age"] = normalize_text(line.split(":", 1)[1])
        elif line.startswith("学历"):
            data["education"] = normalize_text(line.split(":", 1)[1])
        elif line.startswith("国籍"):
            data["country"] = normalize_text(line.split(":", 1)[1])
        elif line.startswith("邮箱"):
            data["email"] = normalize_text(line.split(":", 1)[1])
        elif line.startswith("个人优势"):
            i += 1
            while i < len(paragraphs) and not paragraphs[i].strip().startswith("工作经历"):
                data["skills"].append(normalize_text(paragraphs[i]))
                i += 1
            continue
        elif line.startswith("工作经历"):
            i += 1
            while i < len(paragraphs):
                l = paragraphs[i].strip()
                if "|" in l and ("公司" in l or "科技" in l or "网络" in l):
                    company, period = [normalize_text(x) for x in l.split("|", 1)]
                    job: dict = {"company": company, "period": period, "blocks": []}
                    i += 1
                    while i < len(paragraphs):
                        raw = paragraphs[i]
                        jl = raw.strip()
                        if "|" in jl and i + 1 < len(paragraphs) and (
                            "公司" in jl or "科技" in jl or "网络" in jl
                        ):
                            break
                        if jl.startswith("项目介绍"):
                            job["blocks"].append({"type": "label", "text": raw})
                            i += 1
                            if i < len(paragraphs):
                                job["blocks"].append({"type": "intro", "text": paragraphs[i]})
                                i += 1
                            continue
                        if jl.startswith("工作内容"):
                            job["blocks"].append({"type": "label", "text": raw})
                            i += 1
                            duties = []
                            while i < len(paragraphs):
                                dl = paragraphs[i]
                                dl_strip = dl.strip()
                                if dl_strip.startswith("项目介绍") or (
                                    "|" in dl_strip and ("公司" in dl_strip or "科技" in dl_strip)
                                ):
                                    break
                                if re.match(r"^\d+\.", dl_strip):
                                    duties.append(dl)
                                i += 1
                            job["blocks"].append({"type": "duties", "items": duties})
                            continue
                        job["blocks"].append({"type": "line", "text": raw})
                        i += 1
                    data["jobs"].append(job)
                    continue
                i += 1
            break
        i += 1
    return data


def render_html(data: dict) -> str:
    skills_li = "\n".join(
        f"    <li>{html.escape(s).replace(chr(10), '<br>')}</li>" for s in data["skills"]
    )

    jobs_html = []
    for job in data["jobs"]:
        parts = [
            f"""  <div class="job">
    <div class="job-header">
      <span class="company">{html.escape(job["company"])}</span>
      <span class="period">{html.escape(job["period"])}</span>
    </div>"""
        ]
        for block in job["blocks"]:
            if block["type"] == "line":
                parts.append(f'    <div class="job-project">{html.escape(normalize_text(block["text"]))}</div>')
            elif block["type"] == "label":
                label = normalize_text(block["text"].rstrip("：:") + "：")
                parts.append(f'    <div class="job-label">{html.escape(label)}</div>')
            elif block["type"] == "intro":
                parts.append(f'    <p class="job-intro">{html.escape(normalize_text(block["text"]))}</p>')
            elif block["type"] == "duties":
                items = "\n".join(
                    f"      <li>{html.escape(strip_duty_prefix(it))}</li>"
                    for it in block["items"]
                )
                parts.append(f'    <ol class="duties">\n{items}\n    </ol>')
        parts.append("  </div>")
        jobs_html.append("\n".join(parts))

    return f"""<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<title>{html.escape(data["name"])} — 简历</title>
<style>
  @page {{ size: A4; margin: 14mm 18mm; }}
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  body {{
    font-family: "Microsoft YaHei", "PingFang SC", "Helvetica Neue", Arial, sans-serif;
    font-size: 11pt;
    color: #1a1a1a;
    line-height: 1.48;
    background: #fff;
  }}
  .header {{ text-align: left; margin-bottom: 7mm; }}
  .header .name {{
    font-family: "SimSun", "STSong", "Times New Roman", Georgia, serif;
    font-size: 21pt; font-weight: bold; color: #111;
    letter-spacing: 1px; margin-bottom: 2mm;
  }}
  .header .contact, .header .meta {{
    font-family: "SimSun", "STSong", "Times New Roman", Georgia, serif;
    font-size: 10.5pt; color: #333; margin-bottom: 1mm;
  }}
  .header .meta {{ color: #444; }}
  .header .sep {{ margin: 0 2.5mm; color: #999; }}
  .section {{ margin-bottom: 5.5mm; }}
  .section.skills {{ margin-bottom: 10mm; }}
  .section.experience {{ margin-top: 2mm; }}
  .section-title {{
    font-size: 10.5pt; font-weight: bold; letter-spacing: 2px;
    color: #111; margin-bottom: 1.5mm;
  }}
  .section-line {{ border: none; border-top: 0.6pt solid #111; margin-bottom: 3mm; }}
  .skills ul {{ padding-left: 5mm; list-style-type: disc; }}
  .skills li {{
    font-size: 11pt; color: #333; margin-bottom: 1.5mm;
    line-height: 1.48; text-align: justify;
  }}
  .skills li::marker {{ font-size: 8pt; }}
  .job {{ margin-bottom: 4.5mm; }}
  .job-header {{
    display: flex; justify-content: space-between; align-items: baseline; margin-bottom: 1mm;
  }}
  .job-header .company {{ font-weight: bold; font-size: 11pt; color: #111; }}
  .job-header .period {{
    font-size: 10.5pt; color: #333; white-space: nowrap; flex-shrink: 0; margin-left: 4mm;
  }}
  .job-project {{ font-size: 11pt; color: #111; margin-bottom: 1.5mm; font-weight: 500; }}
  .job-label {{ font-weight: bold; font-size: 11pt; color: #111; margin: 1.5mm 0 1mm 0; }}
  .job-intro {{
    font-size: 11pt; color: #333; text-align: justify; line-height: 1.48; margin-bottom: 2mm;
  }}
  .job ol.duties {{
    padding-left: 5.5mm; list-style-type: decimal; margin: 0;
  }}
  .job ol.duties li {{
    font-size: 11pt; color: #333; margin-bottom: 1.5mm; line-height: 1.48; text-align: justify;
    padding-left: 0.5mm;
  }}
</style>
</head>
<body>

<div class="header">
  <div class="name">{html.escape(data["name"])}</div>
  <div class="contact">{html.escape(data["email"])}<span class="sep">|</span>{html.escape(data["gender"])}<span class="sep">|</span>{html.escape(data["age"])} 岁</div>
  <div class="meta">{html.escape(data["education"])}<span class="sep">|</span>{html.escape(data["country"])}</div>
</div>

<div class="section skills">
  <div class="section-title">个人优势</div>
  <hr class="section-line">
  <ul>
{skills_li}
  </ul>
</div>

<div class="section experience">
  <div class="section-title">工作经历</div>
  <hr class="section-line">

{chr(10).join(jobs_html)}
</div>

</body>
</html>"""


def html_to_pdf(html_path: Path, pdf_path: Path) -> None:
    from playwright.sync_api import sync_playwright

    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page()
        page.goto(html_path.resolve().as_uri(), wait_until="networkidle")
        page.pdf(
            path=str(pdf_path.resolve()),
            format="A4",
            print_background=False,
            display_header_footer=False,
            margin={"top": "14mm", "right": "18mm", "bottom": "14mm", "left": "18mm"},
        )
        browser.close()


def main() -> None:
    docx_path = find_docx()
    paragraphs = load_paragraphs(docx_path)
    data = parse_docx(paragraphs)

    html_path = DOCS / "resume_625.html"
    pdf_path = DOCS / "简历.pdf"

    html_path.write_text(render_html(data), encoding="utf-8")
    html_to_pdf(html_path, pdf_path)

    try:
        from pypdf import PdfReader
        pages = len(PdfReader(str(pdf_path)).pages)
    except ImportError:
        pages = "?"

    print(f"源文件: {docx_path.name}")
    print(f"HTML:   {html_path}")
    print(f"PDF:    {pdf_path}  ({pages} page(s))")


if __name__ == "__main__":
    main()
