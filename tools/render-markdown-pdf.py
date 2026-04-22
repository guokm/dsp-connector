#!/usr/bin/env python3
"""Render a simple Chinese Markdown document to PDF with ReportLab."""

from __future__ import annotations

import html
import re
import sys
from pathlib import Path

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.pdfbase.cidfonts import UnicodeCIDFont
from reportlab.pdfbase import pdfmetrics
from reportlab.platypus import (
    ListFlowable,
    ListItem,
    PageBreak,
    Paragraph,
    Preformatted,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)


PAGE_WIDTH, PAGE_HEIGHT = A4
FONT_NAME = "STSong-Light"


def register_fonts() -> None:
    pdfmetrics.registerFont(UnicodeCIDFont(FONT_NAME))


def build_styles() -> dict[str, ParagraphStyle]:
    base = getSampleStyleSheet()
    return {
        "title": ParagraphStyle(
            "Title",
            parent=base["Title"],
            fontName=FONT_NAME,
            fontSize=22,
            leading=30,
            alignment=TA_CENTER,
            textColor=colors.HexColor("#111827"),
            spaceAfter=12,
            wordWrap="CJK",
        ),
        "h2": ParagraphStyle(
            "H2",
            parent=base["Heading2"],
            fontName=FONT_NAME,
            fontSize=15,
            leading=21,
            textColor=colors.HexColor("#0F4C81"),
            spaceBefore=12,
            spaceAfter=7,
            wordWrap="CJK",
        ),
        "h3": ParagraphStyle(
            "H3",
            parent=base["Heading3"],
            fontName=FONT_NAME,
            fontSize=12,
            leading=18,
            textColor=colors.HexColor("#1F2937"),
            spaceBefore=8,
            spaceAfter=5,
            wordWrap="CJK",
        ),
        "body": ParagraphStyle(
            "Body",
            parent=base["BodyText"],
            fontName=FONT_NAME,
            fontSize=9.4,
            leading=15,
            firstLineIndent=0,
            textColor=colors.HexColor("#1F2937"),
            alignment=TA_LEFT,
            wordWrap="CJK",
            spaceAfter=5,
        ),
        "quote": ParagraphStyle(
            "Quote",
            fontName=FONT_NAME,
            fontSize=8.8,
            leading=14,
            leftIndent=10,
            rightIndent=10,
            textColor=colors.HexColor("#4B5563"),
            backColor=colors.HexColor("#F3F4F6"),
            borderColor=colors.HexColor("#D1D5DB"),
            borderWidth=0.4,
            borderPadding=6,
            wordWrap="CJK",
            spaceAfter=6,
        ),
        "cell": ParagraphStyle(
            "Cell",
            fontName=FONT_NAME,
            fontSize=8.0,
            leading=11,
            textColor=colors.HexColor("#111827"),
            wordWrap="CJK",
        ),
        "header_cell": ParagraphStyle(
            "HeaderCell",
            fontName=FONT_NAME,
            fontSize=8.2,
            leading=11,
            textColor=colors.white,
            wordWrap="CJK",
        ),
        "code": ParagraphStyle(
            "Code",
            fontName="Courier",
            fontSize=7.8,
            leading=10,
            leftIndent=6,
            rightIndent=6,
            backColor=colors.HexColor("#F8FAFC"),
            borderColor=colors.HexColor("#CBD5E1"),
            borderWidth=0.3,
            borderPadding=5,
            textColor=colors.HexColor("#111827"),
        ),
    }


def clean_inline(text: str) -> str:
    text = text.strip()
    text = re.sub(r"`([^`]+)`", r"<font color='#0F4C81'>\1</font>", html.escape(text))
    text = re.sub(r"\*\*([^*]+)\*\*", r"<b>\1</b>", text)
    return text


def parse_table(lines: list[str], start: int, styles: dict[str, ParagraphStyle], width: float):
    rows: list[list[str]] = []
    i = start
    while i < len(lines) and lines[i].strip().startswith("|"):
        parts = [part.strip() for part in lines[i].strip().strip("|").split("|")]
        if not all(re.fullmatch(r":?-{3,}:?", part or "") for part in parts):
            rows.append(parts)
        i += 1
    if not rows:
        return None, i
    max_cols = max(len(row) for row in rows)
    normalized = [row + [""] * (max_cols - len(row)) for row in rows]
    data = []
    for row_index, row in enumerate(normalized):
        row_style = styles["header_cell"] if row_index == 0 else styles["cell"]
        data.append([Paragraph(clean_inline(cell), row_style) for cell in row])
    table = Table(data, colWidths=[width / max_cols] * max_cols, repeatRows=1)
    table.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#0F4C81")),
        ("GRID", (0, 0), (-1, -1), 0.25, colors.HexColor("#CBD5E1")),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("LEFTPADDING", (0, 0), (-1, -1), 4),
        ("RIGHTPADDING", (0, 0), (-1, -1), 4),
        ("TOPPADDING", (0, 0), (-1, -1), 4),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 4),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.white, colors.HexColor("#F8FAFC")]),
    ]))
    return table, i


def flush_paragraph(buffer: list[str], story: list, styles: dict[str, ParagraphStyle]) -> None:
    if not buffer:
        return
    text = " ".join(item.strip() for item in buffer if item.strip())
    if text:
        story.append(Paragraph(clean_inline(text), styles["body"]))
    buffer.clear()


def flush_list(buffer: list[str], story: list, styles: dict[str, ParagraphStyle], ordered: bool) -> None:
    if not buffer:
        return
    items = [ListItem(Paragraph(clean_inline(item), styles["body"]), leftIndent=8) for item in buffer]
    story.append(ListFlowable(
        items,
        bulletType="1" if ordered else "bullet",
        start="1",
        leftIndent=16,
        bulletFontName=FONT_NAME,
        bulletFontSize=8,
    ))
    story.append(Spacer(1, 2))
    buffer.clear()


def markdown_to_story(markdown: str, styles: dict[str, ParagraphStyle], width: float) -> list:
    story: list = []
    lines = markdown.splitlines()
    paragraph_buffer: list[str] = []
    list_buffer: list[str] = []
    list_ordered = False
    in_code = False
    code_buffer: list[str] = []
    first_title = True
    i = 0
    while i < len(lines):
        line = lines[i].rstrip()
        stripped = line.strip()
        if stripped.startswith("```"):
            if in_code:
                story.append(Preformatted("\n".join(code_buffer), styles["code"]))
                story.append(Spacer(1, 4))
                code_buffer.clear()
                in_code = False
            else:
                flush_paragraph(paragraph_buffer, story, styles)
                flush_list(list_buffer, story, styles, list_ordered)
                in_code = True
            i += 1
            continue
        if in_code:
            code_buffer.append(line)
            i += 1
            continue
        if not stripped:
            flush_paragraph(paragraph_buffer, story, styles)
            flush_list(list_buffer, story, styles, list_ordered)
            i += 1
            continue
        if stripped.startswith("|"):
            flush_paragraph(paragraph_buffer, story, styles)
            flush_list(list_buffer, story, styles, list_ordered)
            table, next_i = parse_table(lines, i, styles, width)
            if table:
                story.append(table)
                story.append(Spacer(1, 7))
            i = next_i
            continue
        if stripped.startswith("# "):
            flush_paragraph(paragraph_buffer, story, styles)
            flush_list(list_buffer, story, styles, list_ordered)
            if not first_title:
                story.append(PageBreak())
            story.append(Paragraph(clean_inline(stripped[2:]), styles["title"]))
            story.append(Spacer(1, 8))
            first_title = False
            i += 1
            continue
        if stripped.startswith("## "):
            flush_paragraph(paragraph_buffer, story, styles)
            flush_list(list_buffer, story, styles, list_ordered)
            story.append(Paragraph(clean_inline(stripped[3:]), styles["h2"]))
            i += 1
            continue
        if stripped.startswith("### "):
            flush_paragraph(paragraph_buffer, story, styles)
            flush_list(list_buffer, story, styles, list_ordered)
            story.append(Paragraph(clean_inline(stripped[4:]), styles["h3"]))
            i += 1
            continue
        if stripped.startswith(">"):
            flush_paragraph(paragraph_buffer, story, styles)
            flush_list(list_buffer, story, styles, list_ordered)
            story.append(Paragraph(clean_inline(stripped.lstrip("> ")), styles["quote"]))
            i += 1
            continue
        ordered_match = re.match(r"^\d+\.\s+(.*)$", stripped)
        bullet_match = re.match(r"^[-*]\s+(.*)$", stripped)
        if ordered_match or bullet_match:
            flush_paragraph(paragraph_buffer, story, styles)
            ordered = ordered_match is not None
            if list_buffer and list_ordered != ordered:
                flush_list(list_buffer, story, styles, list_ordered)
            list_ordered = ordered
            list_buffer.append((ordered_match or bullet_match).group(1))
            i += 1
            continue
        flush_list(list_buffer, story, styles, list_ordered)
        paragraph_buffer.append(stripped)
        i += 1
    flush_paragraph(paragraph_buffer, story, styles)
    flush_list(list_buffer, story, styles, list_ordered)
    return story


def draw_footer(canvas, doc):
    canvas.saveState()
    canvas.setFont(FONT_NAME, 8)
    canvas.setFillColor(colors.HexColor("#6B7280"))
    canvas.drawString(20 * mm, 12 * mm, "企业协同空间非开发人员操作手册")
    canvas.drawRightString(PAGE_WIDTH - 20 * mm, 12 * mm, f"第 {doc.page} 页")
    canvas.restoreState()


def render(input_path: Path, output_path: Path) -> None:
    register_fonts()
    styles = build_styles()
    doc = SimpleDocTemplate(
        str(output_path),
        pagesize=A4,
        rightMargin=18 * mm,
        leftMargin=18 * mm,
        topMargin=18 * mm,
        bottomMargin=20 * mm,
        title="企业协同空间非开发人员操作手册",
        author="TDS",
    )
    markdown = input_path.read_text(encoding="utf-8")
    story = markdown_to_story(markdown, styles, doc.width)
    doc.build(story, onFirstPage=draw_footer, onLaterPages=draw_footer)


def main() -> int:
    if len(sys.argv) != 3:
        print("Usage: render-markdown-pdf.py <input.md> <output.pdf>", file=sys.stderr)
        return 2
    render(Path(sys.argv[1]), Path(sys.argv[2]))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
