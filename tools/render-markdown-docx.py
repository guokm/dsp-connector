#!/usr/bin/env python3
"""Render the project's simple Chinese Markdown documents to Word DOCX."""

from __future__ import annotations

import re
import sys
from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


TITLE_RE = re.compile(r"^(#{1,6})\s+(.*)$")
ORDERED_RE = re.compile(r"^\d+\.\s+(.*)$")
BULLET_RE = re.compile(r"^[-*]\s+(.*)$")


def set_run_font(run, size: float | None = None, bold: bool | None = None) -> None:
    run.font.name = "宋体"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold


def add_text_runs(paragraph, text: str, size: float = 10.5) -> None:
    parts = re.split(r"(`[^`]+`|\*\*[^*]+\*\*)", text)
    for part in parts:
        if not part:
            continue
        if part.startswith("`") and part.endswith("`"):
            run = paragraph.add_run(part[1:-1])
            set_run_font(run, size=size)
            run.font.name = "Consolas"
            run._element.rPr.rFonts.set(qn("w:eastAsia"), "Consolas")
            run.font.color.rgb = RGBColor(15, 76, 129)
        elif part.startswith("**") and part.endswith("**"):
            run = paragraph.add_run(part[2:-2])
            set_run_font(run, size=size, bold=True)
        else:
            run = paragraph.add_run(part)
            set_run_font(run, size=size)


def set_cell_shading(cell, fill: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shading = OxmlElement("w:shd")
    shading.set(qn("w:fill"), fill)
    tc_pr.append(shading)


def parse_table(lines: list[str], start: int) -> tuple[list[list[str]], int]:
    rows: list[list[str]] = []
    i = start
    while i < len(lines) and lines[i].strip().startswith("|"):
        parts = [part.strip() for part in lines[i].strip().strip("|").split("|")]
        if not all(re.fullmatch(r":?-{3,}:?", part or "") for part in parts):
            rows.append(parts)
        i += 1
    if not rows:
        return [], i
    width = max(len(row) for row in rows)
    return [row + [""] * (width - len(row)) for row in rows], i


def add_table(document: Document, rows: list[list[str]]) -> None:
    table = document.add_table(rows=len(rows), cols=len(rows[0]))
    table.style = "Table Grid"
    for row_index, row in enumerate(rows):
        for col_index, value in enumerate(row):
            cell = table.cell(row_index, col_index)
            if row_index == 0:
                set_cell_shading(cell, "1F4E79")
            paragraph = cell.paragraphs[0]
            add_text_runs(paragraph, value, size=9)
            for run in paragraph.runs:
                if row_index == 0:
                    run.font.bold = True
                    run.font.color.rgb = RGBColor(255, 255, 255)
    document.add_paragraph()


def add_heading(document: Document, level: int, text: str, title_seen: bool) -> bool:
    if level == 1 and title_seen:
        document.add_section(WD_SECTION.NEW_PAGE)
    paragraph = document.add_heading(level=min(level, 4))
    add_text_runs(paragraph, text, size=22 if level == 1 else max(16 - level, 11))
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER if level == 1 else WD_ALIGN_PARAGRAPH.LEFT
    return title_seen or level == 1


def render(markdown_path: Path, output_path: Path) -> None:
    document = Document()
    section = document.sections[0]
    section.top_margin = Cm(2.0)
    section.bottom_margin = Cm(2.0)
    section.left_margin = Cm(2.0)
    section.right_margin = Cm(2.0)

    styles = document.styles
    styles["Normal"].font.name = "宋体"
    styles["Normal"]._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    styles["Normal"].font.size = Pt(10.5)

    lines = markdown_path.read_text(encoding="utf-8").splitlines()
    in_code = False
    code_buffer: list[str] = []
    title_seen = False
    i = 0
    while i < len(lines):
        raw = lines[i].rstrip()
        stripped = raw.strip()

        if stripped.startswith("```"):
            if in_code:
                paragraph = document.add_paragraph(style="Intense Quote")
                run = paragraph.add_run("\n".join(code_buffer))
                set_run_font(run, size=8.5)
                run.font.name = "Consolas"
                run._element.rPr.rFonts.set(qn("w:eastAsia"), "Consolas")
                code_buffer.clear()
                in_code = False
            else:
                in_code = True
            i += 1
            continue
        if in_code:
            code_buffer.append(raw)
            i += 1
            continue
        if not stripped:
            i += 1
            continue
        if stripped.startswith("|"):
            rows, next_i = parse_table(lines, i)
            if rows:
                add_table(document, rows)
            i = next_i
            continue

        heading = TITLE_RE.match(stripped)
        if heading:
            level = len(heading.group(1))
            title_seen = add_heading(document, level, heading.group(2), title_seen)
            i += 1
            continue

        ordered = ORDERED_RE.match(stripped)
        bullet = BULLET_RE.match(stripped)
        if ordered or bullet:
            paragraph = document.add_paragraph(style="List Number" if ordered else "List Bullet")
            add_text_runs(paragraph, (ordered or bullet).group(1))
            i += 1
            continue

        if stripped.startswith(">"):
            paragraph = document.add_paragraph(style="Intense Quote")
            add_text_runs(paragraph, stripped.lstrip("> ").strip())
            i += 1
            continue

        paragraph = document.add_paragraph()
        add_text_runs(paragraph, stripped)
        paragraph.paragraph_format.first_line_indent = Cm(0.74)
        i += 1

    output_path.parent.mkdir(parents=True, exist_ok=True)
    document.save(output_path)


def main() -> int:
    if len(sys.argv) != 3:
        print("Usage: render-markdown-docx.py <input.md> <output.docx>", file=sys.stderr)
        return 2
    render(Path(sys.argv[1]), Path(sys.argv[2]))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
