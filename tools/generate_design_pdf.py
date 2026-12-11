from __future__ import annotations

import html
import math
import re
import sys
from pathlib import Path

from reportlab.graphics.shapes import Drawing, Line, Rect, String
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_LEFT
from reportlab.lib.pagesizes import A4, landscape
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.platypus import (
    KeepTogether,
    Image,
    PageBreak,
    Paragraph,
    Preformatted,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs" / "HotelHub_Design_Document.md"
OUTPUT = ROOT / "docs" / "HotelHub_Design_Document.pdf"


def inline_markup(text: str) -> str:
    escaped = html.escape(text.strip())
    escaped = re.sub(r"`([^`]+)`", r'<font name="Courier">\1</font>', escaped)
    escaped = re.sub(r"\*\*([^*]+)\*\*", r"<b>\1</b>", escaped)
    return escaped


def styles():
    base = getSampleStyleSheet()
    base.add(ParagraphStyle(
        name="DocTitle", parent=base["Title"], fontName="Helvetica-Bold",
        fontSize=25, leading=30, textColor=colors.HexColor("#17324D"),
        alignment=TA_CENTER, spaceAfter=12,
    ))
    base.add(ParagraphStyle(
        name="CoverSub", parent=base["BodyText"], fontName="Helvetica",
        fontSize=11, leading=15, alignment=TA_CENTER, spaceAfter=10,
        textColor=colors.HexColor("#315D6F"),
    ))
    base.add(ParagraphStyle(
        name="H1x", parent=base["Heading1"], fontName="Helvetica-Bold",
        fontSize=17, leading=21, textColor=colors.HexColor("#17324D"),
        spaceBefore=10, spaceAfter=8,
    ))
    base.add(ParagraphStyle(
        name="H2x", parent=base["Heading2"], fontName="Helvetica-Bold",
        fontSize=13, leading=16, textColor=colors.HexColor("#1F5A7A"),
        spaceBefore=8, spaceAfter=5,
    ))
    base.add(ParagraphStyle(
        name="H3x", parent=base["Heading3"], fontName="Helvetica-BoldOblique",
        fontSize=11, leading=14, textColor=colors.HexColor("#315D6F"),
        spaceBefore=6, spaceAfter=4,
    ))
    base.add(ParagraphStyle(
        name="Bodyx", parent=base["BodyText"], fontName="Helvetica",
        fontSize=9.2, leading=12.2, alignment=TA_LEFT, spaceAfter=4,
    ))
    base.add(ParagraphStyle(
        name="Notex", parent=base["BodyText"], fontName="Helvetica-Oblique",
        fontSize=9, leading=12, backColor=colors.HexColor("#EEF4F7"),
        borderColor=colors.HexColor("#93AFC0"), borderWidth=0.5,
        borderPadding=7, spaceBefore=4, spaceAfter=7,
    ))
    base.add(ParagraphStyle(
        name="Codex", parent=base["Code"], fontName="Courier",
        fontSize=7.5, leading=9.5, leftIndent=7, rightIndent=7,
        backColor=colors.HexColor("#F4F6F8"), borderPadding=6,
        spaceBefore=4, spaceAfter=7,
    ))
    base.add(ParagraphStyle(
        name="TableHead", parent=base["BodyText"], fontName="Helvetica-Bold",
        fontSize=7.5, leading=9, textColor=colors.white,
    ))
    base.add(ParagraphStyle(
        name="TableCell", parent=base["BodyText"], fontName="Helvetica",
        fontSize=7.2, leading=9,
    ))
    base.add(ParagraphStyle(
        name="Bulletx", parent=base["BodyText"], fontName="Helvetica",
        fontSize=9.2, leading=12, leftIndent=12, firstLineIndent=-8, spaceAfter=2,
    ))
    for name in ("H1x", "H2x", "H3x"):
        base[name].keepWithNext = True
    base.add(ParagraphStyle(name="CodeLabel", parent=base["Bodyx"], keepWithNext=True))
    return base


def package_box(drawing: Drawing, x: float, y: float, width: float, height: float,
                title: str, body: str, fill: str) -> None:
    drawing.add(Rect(x, y, width, height, rx=6, ry=6,
                     fillColor=colors.HexColor(fill), strokeColor=colors.HexColor("#36596D"),
                     strokeWidth=1.1))
    drawing.add(String(x + width / 2, y + height - 15, title,
                       fontName="Helvetica-Bold", fontSize=9, textAnchor="middle",
                       fillColor=colors.HexColor("#17324D")))
    for index, line in enumerate(body.split("\n")):
        drawing.add(String(x + width / 2, y + height - 29 - index * 10, line,
                           fontName="Helvetica", fontSize=6.8, textAnchor="middle",
                           fillColor=colors.HexColor("#243B4A")))


def arrow(drawing: Drawing, x1: float, y1: float, x2: float, y2: float) -> None:
    drawing.add(Line(x1, y1, x2, y2, strokeColor=colors.HexColor("#4D6D7D"), strokeWidth=1))
    direction = math.atan2(y2 - y1, x2 - x1)
    size = 5
    for offset in (math.pi * 0.82, -math.pi * 0.82):
        drawing.add(Line(
            x2, y2,
            x2 + size * math.cos(direction + offset),
            y2 + size * math.sin(direction + offset),
            strokeColor=colors.HexColor("#4D6D7D"), strokeWidth=1,
        ))


def architecture_overview() -> Drawing:
    d = Drawing(720, 330)
    d.add(String(360, 314, "HotelHub package and pattern overview",
                 fontName="Helvetica-Bold", fontSize=14, textAnchor="middle",
                 fillColor=colors.HexColor("#17324D")))
    package_box(d, 20, 238, 120, 54, "app", "ConsoleMenu\nAcceptance runner", "#E8F2F7")
    package_box(d, 175, 238, 140, 54, "service", "BookingService\nuse cases", "#DDEEF4")
    package_box(d, 350, 238, 150, 54, "booking", "Builder + State\nBooking aggregate", "#E6F3E8")
    package_box(d, 545, 238, 150, 54, "model", "Rooms + value objects\nGuest + statuses", "#F3F0DF")

    package_box(d, 20, 140, 130, 60, "command", "Command objects\nundo / redo", "#F2E8F5")
    package_box(d, 180, 140, 130, 60, "pricing", "Strategy + Decorator\npricing + refunds", "#E6F3E8")
    package_box(d, 345, 140, 130, 60, "payment", "Adapter\nPayFast + GlobalPay", "#F7E9E6")
    package_box(d, 510, 140, 180, 60, "notification", "Observer\nemail / SMS / audit / tasks", "#E8F2F7")

    package_box(d, 20, 42, 130, 60, "factory", "Factory Method\nrooms.txt loader", "#F3F0DF")
    package_box(d, 180, 42, 130, 60, "repository", "Repository ports\nin-memory adapters", "#EEF0F2")
    package_box(d, 345, 42, 130, 60, "housekeeping", "Task workflow\nroom cleaning", "#F3F0DF")
    package_box(d, 510, 42, 180, 60, "report", "Occupancy + revenue\ntext exporter", "#EEF0F2")

    arrow(d, 140, 265, 175, 265)
    arrow(d, 315, 265, 350, 265)
    arrow(d, 500, 265, 545, 265)
    arrow(d, 235, 238, 235, 200)
    arrow(d, 275, 238, 390, 200)
    arrow(d, 300, 246, 555, 200)
    arrow(d, 390, 238, 280, 200)
    arrow(d, 100, 238, 85, 200)
    arrow(d, 600, 140, 410, 102)
    arrow(d, 345, 72, 310, 72)
    return d


def make_table(rows: list[list[str]], style_sheet) -> Table:
    columns = len(rows[0])
    if columns == 5:
        widths = [22 * mm, 35 * mm, 67 * mm, 38 * mm, 86 * mm]
    elif columns == 2:
        widths = [52 * mm, 192 * mm]
    else:
        usable = 252 * mm
        widths = [usable / columns] * columns
    data = []
    for row_index, row in enumerate(rows):
        style = style_sheet["TableHead"] if row_index == 0 else style_sheet["TableCell"]
        data.append([Paragraph(inline_markup(cell), style) for cell in row])
    table = Table(data, colWidths=widths, repeatRows=1, hAlign="LEFT")
    table.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#285A73")),
        ("GRID", (0, 0), (-1, -1), 0.35, colors.HexColor("#9DAFB8")),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("LEFTPADDING", (0, 0), (-1, -1), 4),
        ("RIGHTPADDING", (0, 0), (-1, -1), 4),
        ("TOPPADDING", (0, 0), (-1, -1), 4),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 4),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1),
         [colors.white, colors.HexColor("#F5F8FA")]),
    ]))
    return table


def parse_markdown(source: str, style_sheet) -> list:
    lines = source.splitlines()
    story = []
    paragraph: list[str] = []
    in_code = False
    code_lines: list[str] = []
    index = 0
    cover_subtitle_pending = False

    def flush_paragraph() -> None:
        nonlocal cover_subtitle_pending
        if paragraph:
            paragraph_style = style_sheet["CoverSub"] if cover_subtitle_pending else style_sheet["Bodyx"]
            if paragraph == ["Legacy code:"]:
                paragraph_style = style_sheet["CodeLabel"]
            story.append(Paragraph(inline_markup(" ".join(paragraph)), paragraph_style))
            paragraph.clear()
            cover_subtitle_pending = False

    while index < len(lines):
        line = lines[index]
        stripped = line.strip()
        image_match = re.fullmatch(r"!\[([^]]*)\]\(([^)]+)\)", stripped)
        if image_match and not in_code:
            flush_paragraph()
            graphic = Image(str(SOURCE.parent / image_match.group(2)))
            factor = min(1.0, 720 / graphic.imageWidth, (280 if "pattern-" in image_match.group(2) else 385) / graphic.imageHeight)
            graphic.drawWidth = graphic.imageWidth * factor
            graphic.drawHeight = graphic.imageHeight * factor
            story.append(graphic)
            story.append(Spacer(1, 7))
            index += 1
            continue
        if stripped.startswith("```"):
            flush_paragraph()
            if in_code:
                story.append(Preformatted("\n".join(code_lines), style_sheet["Codex"]))
                code_lines.clear()
                in_code = False
            else:
                in_code = True
            index += 1
            continue
        if in_code:
            code_lines.append(line)
            index += 1
            continue
        if stripped.startswith("|") and index + 1 < len(lines) and lines[index + 1].strip().startswith("|"):
            flush_paragraph()
            table_lines = []
            while index < len(lines) and lines[index].strip().startswith("|"):
                table_lines.append(lines[index].strip())
                index += 1
            rows = []
            for table_index, table_line in enumerate(table_lines):
                cells = [cell.strip() for cell in table_line.strip("|").split("|")]
                if table_index == 1 and all(re.fullmatch(r":?-+:?", cell) for cell in cells):
                    continue
                rows.append(cells)
            story.append(make_table(rows, style_sheet))
            story.append(Spacer(1, 6))
            continue
        if not stripped:
            flush_paragraph()
            index += 1
            continue
        if stripped.startswith("# "):
            flush_paragraph()
            story.append(Spacer(1, 115))
            story.append(Paragraph(inline_markup(stripped[2:]), style_sheet["DocTitle"]))
            story.append(Spacer(1, 12))
            cover_subtitle_pending = True
        elif stripped.startswith("## "):
            flush_paragraph()
            if story:
                story.append(PageBreak())
            story.append(Paragraph(inline_markup(stripped[3:]), style_sheet["H1x"]))
        elif stripped.startswith("### "):
            flush_paragraph()
            story.append(Paragraph(inline_markup(stripped[4:]), style_sheet["H2x"]))
            if stripped.startswith("### Class detail:") or (stripped.startswith("### 4.") and not stripped.startswith("### 4.1 ")):
                story.insert(len(story) - 1, PageBreak())
            if stripped.startswith("### 3.3"):
                heading = story.pop()
                story.append(KeepTogether([
                    heading, Spacer(1, 5), architecture_overview(), Spacer(1, 7)
                ]))
        elif stripped.startswith("#### "):
            flush_paragraph()
            story.append(Paragraph(inline_markup(stripped[5:]), style_sheet["H3x"]))
        elif stripped.startswith("> "):
            flush_paragraph()
            story.append(Paragraph(inline_markup(stripped[2:]), style_sheet["Notex"]))
        elif re.match(r"^[-*] ", stripped):
            flush_paragraph()
            story.append(Paragraph("- " + inline_markup(stripped[2:]), style_sheet["Bulletx"]))
        elif re.match(r"^\d+\. ", stripped):
            flush_paragraph()
            story.append(Paragraph(inline_markup(stripped), style_sheet["Bulletx"]))
        else:
            paragraph.append(stripped)
        index += 1
    flush_paragraph()
    return story


def header_footer(canvas, document) -> None:
    canvas.saveState()
    width, height = landscape(A4)
    canvas.setStrokeColor(colors.HexColor("#B7C6CE"))
    canvas.setLineWidth(0.5)
    canvas.line(18 * mm, height - 13 * mm, width - 18 * mm, height - 13 * mm)
    canvas.setFont("Helvetica", 7.5)
    canvas.setFillColor(colors.HexColor("#5A6F7A"))
    canvas.drawString(18 * mm, height - 10 * mm, "Advanced Software Engineering - HotelHub")
    canvas.drawRightString(width - 18 * mm, 10 * mm, "Page " + str(document.page))
    canvas.restoreState()


def main() -> int:
    style_sheet = styles()
    story = parse_markdown(SOURCE.read_text(encoding="utf-8"), style_sheet)
    document = SimpleDocTemplate(
        str(OUTPUT), pagesize=landscape(A4),
        rightMargin=18 * mm, leftMargin=18 * mm,
        topMargin=18 * mm, bottomMargin=16 * mm,
        title="HotelHub Design Document", author="HotelHub Team",
    )
    document.build(story, onFirstPage=header_footer, onLaterPages=header_footer)
    print(OUTPUT)
    return 0


if __name__ == "__main__":
    sys.exit(main())
