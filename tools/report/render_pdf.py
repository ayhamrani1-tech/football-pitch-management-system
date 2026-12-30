"""Renders the document model to a landscape A4 PDF with ReportLab."""
from __future__ import annotations

import re
import textwrap
from pathlib import Path
from typing import BinaryIO
from xml.sax.saxutils import escape

from reportlab.lib import colors
from reportlab.lib.enums import TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import A4, landscape
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import cm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen import canvas as rl_canvas
from reportlab.platypus import (BaseDocTemplate, CondPageBreak, Frame, PageBreak, PageTemplate, Paragraph, Spacer,
                                Table, TableStyle, XPreformatted)

import model as m

NAVY = colors.HexColor("#14365D")
LIGHT = colors.HexColor("#EEF3F8")
GRID = colors.HexColor("#B7C4D3")
CODE_BG = colors.HexColor("#F6F8FA")
RESULT_COLORS = {"pass": colors.HexColor("#1B5E20"), "met": colors.HexColor("#1B5E20"),
                 "fail": colors.HexColor("#B71C1C"), "not met": colors.HexColor("#B71C1C"),
                 "not run": colors.HexColor("#6D6D6D")}

MARGINS = (1.5 * cm, 1.5 * cm, 2.1 * cm, 1.8 * cm)    # left, right, top, bottom


# ---------------------------------------------------------------------- fonts

def register_fonts() -> dict:
    windir = Path("C:/Windows/Fonts")
    families = {
        "Serif": ("times.ttf", "timesbd.ttf", "timesi.ttf", "timesbi.ttf"),
        "Sans": ("arial.ttf", "arialbd.ttf", "ariali.ttf", "arialbi.ttf"),
        "Mono": ("consola.ttf", "consolab.ttf", "consolai.ttf", "consolaz.ttf"),
    }
    fallback = {"Serif": ("Times-Roman", "Times-Bold"), "Sans": ("Helvetica", "Helvetica-Bold"),
                "Mono": ("Courier", "Courier-Bold")}
    names = {}
    for fam, files in families.items():
        paths = [windir / f for f in files]
        if all(p.exists() for p in paths):
            regular, bold, italic, bold_italic = (f"{fam}", f"{fam}-Bold", f"{fam}-Italic", f"{fam}-BoldItalic")
            for name, path in zip((regular, bold, italic, bold_italic), paths):
                pdfmetrics.registerFont(TTFont(name, str(path)))
            pdfmetrics.registerFontFamily(fam, normal=regular, bold=bold, italic=italic, boldItalic=bold_italic)
            names[fam] = (regular, bold)
        else:
            names[fam] = fallback[fam]
    return names


FONTS = register_fonts()
SERIF, SERIF_B = FONTS["Serif"]
SANS, SANS_B = FONTS["Sans"]
MONO, MONO_B = FONTS["Mono"]


def styles() -> dict:
    return {
        "body": ParagraphStyle("body", fontName=SERIF, fontSize=11, leading=15, alignment=TA_JUSTIFY, spaceAfter=7),
        "note": ParagraphStyle("note", fontName=SERIF, fontSize=9.5, leading=12.5, textColor=colors.HexColor("#333333"),
                               spaceAfter=6, alignment=TA_LEFT),
        "caption": ParagraphStyle("caption", fontName=SANS_B, fontSize=9, leading=11.5, textColor=NAVY, spaceBefore=4,
                                  spaceAfter=4),
        "caption_next": ParagraphStyle("caption_next", fontName=SANS_B, fontSize=9, leading=11.5, textColor=NAVY,
                                       spaceBefore=4, spaceAfter=4, keepWithNext=1),
        "h1": ParagraphStyle("h1", fontName=SANS_B, fontSize=17, leading=21, textColor=NAVY, spaceBefore=4, spaceAfter=10,
                             keepWithNext=1),
        "h2": ParagraphStyle("h2", fontName=SANS_B, fontSize=12.5, leading=16, textColor=NAVY, spaceBefore=10, spaceAfter=6,
                             keepWithNext=1),
        "h3": ParagraphStyle("h3", fontName=SANS_B, fontSize=10.5, leading=14, textColor=colors.HexColor("#22313F"),
                             spaceBefore=8, spaceAfter=4, keepWithNext=1),
        "cell": ParagraphStyle("cell", fontName=SANS, fontSize=8.7, leading=10.6, alignment=TA_LEFT),
        "cell_b": ParagraphStyle("cell_b", fontName=SANS_B, fontSize=8.7, leading=10.6, alignment=TA_LEFT),
        "head": ParagraphStyle("head", fontName=SANS_B, fontSize=8.8, leading=10.8, textColor=colors.white),
        "kv_key": ParagraphStyle("kv_key", fontName=SANS_B, fontSize=9, leading=11.5, textColor=NAVY),
        "kv_val": ParagraphStyle("kv_val", fontName=SERIF, fontSize=10, leading=12.8),
        "code": ParagraphStyle("code", fontName=MONO, fontSize=8.6, leading=11.2, backColor=CODE_BG, borderPadding=(5, 6, 5, 6),
                               borderColor=colors.HexColor("#D0D7DE"), borderWidth=0.5, spaceBefore=4, spaceAfter=8),
    }


ST = styles()


def inline(text: str) -> str:
    """Escapes text for ReportLab paragraphs and converts **bold** markers."""
    out = escape(str(text))
    return re.sub(r"\*\*(.+?)\*\*", r"<b>\1</b>", out)


# ---------------------------------------------------------------------- canvas with "Page N of M"

class NumberedCanvas(rl_canvas.Canvas):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        self._saved_pages = []

    def showPage(self):
        self._saved_pages.append(dict(self.__dict__))
        self._startPage()

    def save(self):
        total = len(self._saved_pages)
        for state in self._saved_pages:
            self.__dict__.update(state)
            w, _ = self._pagesize
            self.setFont(SANS, 8)
            self.setFillColor(colors.HexColor("#555555"))
            self.drawRightString(w - MARGINS[1], 1.0 * cm, f"Page {self._pageNumber} of {total}")
            super().showPage()
        super().save()


# ---------------------------------------------------------------------- document template

class ReportDoc(BaseDocTemplate):
    def __init__(self, filename, header_title: str, footer_text: str, **kw):
        super().__init__(filename, pagesize=landscape(A4), **kw)
        self.header_title = header_title
        self.footer_text = footer_text
        self.current_chapter = ""
        self._heading_seq = 0
        left, right, top, bottom = MARGINS
        w, h = landscape(A4)
        frame = Frame(left, bottom, w - left - right, h - top - bottom, id="l")
        self.addPageTemplates([PageTemplate(id="landscape", frames=[frame], pagesize=landscape(A4),
                                            onPageEnd=self._decorate)])

    def _decorate(self, canv, doc):
        w, h = canv._pagesize
        left, right = MARGINS[:2]
        canv.saveState()
        canv.setStrokeColor(NAVY)
        canv.setLineWidth(0.6)
        canv.line(left, h - 1.45 * cm, w - right, h - 1.45 * cm)
        canv.setFont(SANS_B, 8.5)
        canv.setFillColor(NAVY)
        canv.drawString(left, h - 1.25 * cm, self.header_title)
        canv.setFont(SANS, 8)
        canv.setFillColor(colors.HexColor("#444444"))
        chapter = self.current_chapter if len(self.current_chapter) < 90 else self.current_chapter[:87] + "..."
        canv.drawRightString(w - right, h - 1.25 * cm, chapter)
        canv.setStrokeColor(GRID)
        canv.line(left, 1.35 * cm, w - right, 1.35 * cm)
        canv.setFillColor(colors.HexColor("#555555"))
        canv.drawString(left, 1.0 * cm, self.footer_text)
        canv.restoreState()

    def beforeDocument(self):
        self._heading_seq = 0
        self.current_chapter = ""

    def afterFlowable(self, flowable):
        level = getattr(flowable, "toc_level", None)
        if level is None:
            return
        text = flowable.getPlainText()
        if level == 0:
            self.current_chapter = text.partition(":")[0] if text.startswith("Requirement #") else (
                "" if text == self.header_title else text)
        self._heading_seq += 1
        key = f"h{self._heading_seq}"
        self.canv.bookmarkPage(key)
        self.canv.addOutlineEntry(text, key, level=level, closed=level > 0)


# ---------------------------------------------------------------------- flowable builders

def heading(text: str, level: int) -> Paragraph:
    style = ST["h1" if level == 1 else "h2" if level == 2 else "h3"]
    p = Paragraph(inline(text), style)
    if level <= 2:
        p.toc_level = level - 1
    return p


def build_table(t: m.Table, available_width: float, follows_heading: bool = False) -> list:
    total = sum(t.widths)
    col_widths = [available_width * w / total for w in t.widths]
    header = [Paragraph(inline(h), ST["head"]) for h in t.headers]
    data = [header]
    style_cmds = [
        ("BACKGROUND", (0, 0), (-1, 0), NAVY),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("GRID", (0, 0), (-1, -1), 0.4, GRID),
        ("LEFTPADDING", (0, 0), (-1, -1), 3.5),
        ("RIGHTPADDING", (0, 0), (-1, -1), 3.5),
        ("TOPPADDING", (0, 0), (-1, -1), 2.5),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 2.5),
    ]
    for r_idx, row in enumerate(t.rows, start=1):
        cells = []
        for c_idx, value in enumerate(row):
            text = inline(value).replace("\n", "<br/>")
            if t.result_col is not None and c_idx == t.result_col:
                color = RESULT_COLORS.get(str(value).strip().lower())
                if color is not None:
                    text = f'<font color="{color.hexval()}"><b>{text}</b></font>'
            cells.append(Paragraph(text, ST["cell_b"] if c_idx == 0 else ST["cell"]))
        data.append(cells)
        if r_idx % 2 == 0:
            style_cmds.append(("BACKGROUND", (0, r_idx), (-1, r_idx), LIGHT))
    table = Table(data, colWidths=col_widths, repeatRows=1, splitByRow=1, hAlign="LEFT")
    table.setStyle(TableStyle(style_cmds))
    out = [Paragraph(inline(t.caption), ST["caption"] if not follows_heading else ST["caption_next"]), table]
    if not follows_heading:
        # A break between a keepWithNext heading and the caption would split the heading from its table.
        preview = Table(data[:2], colWidths=col_widths, style=TableStyle(style_cmds[:7]))
        out.insert(0, CondPageBreak(preview.wrap(available_width, 1000)[1] + 25))
    if t.note:
        out.append(Spacer(1, 3))
        out.append(Paragraph(inline(t.note), ST["note"]))
    out.append(Spacer(1, 6))
    return out


def build_kv(kv: m.KeyValue, available_width: float) -> list:
    rows = []
    for key, value in kv.rows:
        if isinstance(value, list):
            val = "<br/>".join(f"\u2022 {inline(v)}" for v in value)
        else:
            val = inline(value)
        rows.append([Paragraph(inline(key), ST["kv_key"]), Paragraph(val, ST["kv_val"])])
    table = Table(rows, colWidths=[available_width * 0.24, available_width * 0.76], hAlign="LEFT")
    table.setStyle(TableStyle([
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("BACKGROUND", (0, 0), (0, -1), LIGHT),
        ("GRID", (0, 0), (-1, -1), 0.4, GRID),
        ("LEFTPADDING", (0, 0), (-1, -1), 5),
        ("RIGHTPADDING", (0, 0), (-1, -1), 5),
        ("TOPPADDING", (0, 0), (-1, -1), 3.5),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 3.5),
    ]))
    return [table, Spacer(1, 8)]


GHERKIN_KEYWORDS = re.compile(r"^(\s*)(Feature:|Background:|Scenario Outline:|Scenario:|Examples:|Given |When |Then |And |But )")


def build_code(code: m.Code, width_chars: int) -> list:
    lines = []
    for raw in code.text.splitlines():
        indent = len(raw) - len(raw.lstrip())
        wrapped = textwrap.wrap(raw, width=width_chars, subsequent_indent=" " * (indent + 4),
                                break_long_words=True, break_on_hyphens=False, drop_whitespace=False) or [""]
        for w in wrapped:
            text = escape(w)
            text = GHERKIN_KEYWORDS.sub(lambda mt: f"{mt.group(1)}<b>{escape(mt.group(2))}</b>", text)
            if w.lstrip().startswith("@"):
                text = f'<font color="#2E7D32">{text}</font>'
            elif w.lstrip().startswith("#"):
                text = f'<font color="#6A737D">{text}</font>'
            lines.append(text)
    return [XPreformatted("\n".join(lines), ST["code"])]


# ---------------------------------------------------------------------- main entry

def render(blocks: list, out_path: Path | BinaryIO, header_title: str, footer_text: str) -> None:
    filename = str(out_path) if isinstance(out_path, Path) else out_path
    doc = ReportDoc(filename, header_title=header_title, footer_text=footer_text,
                    title=header_title, author="Football Pitch Management System team",
                    subject="Software Requirements, BDD Specification and Testing Report")
    width = landscape(A4)[0] - MARGINS[0] - MARGINS[1] - 12
    story = []

    for idx, b in enumerate(blocks):
        nxt = blocks[idx + 1] if idx + 1 < len(blocks) else None
        if isinstance(b, m.PageBreak):
            story.append(PageBreak())
        elif isinstance(b, m.Heading):
            if b.level == 1:
                if story and not isinstance(story[-1], PageBreak):
                    story.append(PageBreak())
                story.append(heading(b.text, 1))
            elif b.level == 2:
                story.append(CondPageBreak((5.5 if isinstance(nxt, m.Table) else 3.2) * cm))
                story.append(heading(b.text, 2))
            elif isinstance(nxt, m.Code):
                story.append(CondPageBreak(3.2 * cm))
                story.append(Paragraph(inline(b.text), ParagraphStyle("code_heading", parent=ST["h3"], keepWithNext=0)))
            else:
                story.append(heading(b.text, 3))
        elif isinstance(b, m.Para):
            story.append(Paragraph(inline(b.text), ST["body"]))
        elif isinstance(b, m.KeyValue):
            story.extend(build_kv(b, width))
        elif isinstance(b, m.Table):
            story.extend(build_table(b, width, follows_heading=isinstance(blocks[idx - 1], m.Heading)))
        elif isinstance(b, m.Code):
            chars = int((width - 14) / pdfmetrics.stringWidth("M", MONO_B, ST["code"].fontSize))
            story.extend(build_code(b, chars))

    doc.build(story, canvasmaker=NumberedCanvas)
