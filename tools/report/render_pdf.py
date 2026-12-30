"""Renders the document model to an academic PDF with ReportLab."""
from __future__ import annotations

import re
import textwrap
from pathlib import Path
from typing import BinaryIO
from xml.sax.saxutils import escape

from reportlab.graphics.charts.barcharts import HorizontalBarChart
from reportlab.graphics.charts.legends import Legend
from reportlab.graphics.shapes import Drawing, Line, Rect, String
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import A4, landscape
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import cm
from reportlab.lib.utils import ImageReader
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen import canvas as rl_canvas
from reportlab.platypus import (BaseDocTemplate, CondPageBreak, Flowable, Frame, Image, KeepTogether, NextPageTemplate,
                                PageBreak, PageTemplate, Paragraph, Spacer, Table, TableStyle, XPreformatted)
from reportlab.platypus.tableofcontents import TableOfContents

import model as m

NAVY = colors.HexColor("#14365D")
ACCENT = colors.HexColor("#2E7D32")
LIGHT = colors.HexColor("#EEF3F8")
GRID = colors.HexColor("#B7C4D3")
CODE_BG = colors.HexColor("#F6F8FA")
RESULT_COLORS = {"pass": colors.HexColor("#1B5E20"), "passed": colors.HexColor("#1B5E20"), "met": colors.HexColor("#1B5E20"),
                 "fail": colors.HexColor("#B71C1C"), "failed": colors.HexColor("#B71C1C"), "not met": colors.HexColor("#B71C1C"),
                 "not run": colors.HexColor("#6D6D6D")}

PORTRAIT_MARGINS = (2.2 * cm, 2.2 * cm, 2.4 * cm, 2.2 * cm)    # left, right, top, bottom
LANDSCAPE_MARGINS = (1.5 * cm, 1.5 * cm, 2.1 * cm, 1.8 * cm)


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
    s = {
        "body": ParagraphStyle("body", fontName=SERIF, fontSize=11, leading=15, alignment=TA_JUSTIFY, spaceAfter=7),
        "note": ParagraphStyle("note", fontName=SERIF, fontSize=9.5, leading=12.5, textColor=colors.HexColor("#333333"),
                               spaceAfter=6, alignment=TA_LEFT),
        "small": ParagraphStyle("small", fontName=SERIF, fontSize=9, leading=11.5),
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
        "bullet": ParagraphStyle("bullet", fontName=SERIF, fontSize=11, leading=14.5, leftIndent=14, bulletIndent=3,
                                 spaceAfter=3, alignment=TA_LEFT),
        "cell": ParagraphStyle("cell", fontName=SANS, fontSize=8.7, leading=10.6, alignment=TA_LEFT),
        "cell_b": ParagraphStyle("cell_b", fontName=SANS_B, fontSize=8.7, leading=10.6, alignment=TA_LEFT),
        "head": ParagraphStyle("head", fontName=SANS_B, fontSize=8.8, leading=10.8, textColor=colors.white),
        "kv_key": ParagraphStyle("kv_key", fontName=SANS_B, fontSize=9, leading=11.5, textColor=NAVY),
        "kv_val": ParagraphStyle("kv_val", fontName=SERIF, fontSize=10, leading=12.8),
        "code": ParagraphStyle("code", fontName=MONO, fontSize=8.6, leading=11.2, backColor=CODE_BG, borderPadding=(5, 6, 5, 6),
                               borderColor=colors.HexColor("#D0D7DE"), borderWidth=0.5, spaceBefore=4, spaceAfter=8),
        "toc1": ParagraphStyle("toc1", fontName=SANS_B, fontSize=10, leading=13, leftIndent=0, spaceBefore=3),
        "toc2": ParagraphStyle("toc2", fontName=SERIF, fontSize=9.5, leading=12, leftIndent=16),
        "cover_title": ParagraphStyle("cover_title", fontName=SANS_B, fontSize=26, leading=32, alignment=TA_CENTER, textColor=NAVY),
        "cover_sub": ParagraphStyle("cover_sub", fontName=SERIF, fontSize=15, leading=20, alignment=TA_CENTER,
                                    textColor=colors.HexColor("#333333")),
        "cover_line": ParagraphStyle("cover_line", fontName=SERIF, fontSize=12, leading=17, alignment=TA_CENTER),
    }
    return s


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
            if not getattr(self, "_fpms_no_footer", False):
                w, _ = self._pagesize
                right = LANDSCAPE_MARGINS[1] if w > A4[0] else PORTRAIT_MARGINS[1]
                self.setFont(SANS, 8)
                self.setFillColor(colors.HexColor("#555555"))
                self.drawRightString(w - right, 1.0 * cm, f"Page {self._pageNumber} of {total}")
            super().showPage()
        super().save()


# ---------------------------------------------------------------------- document template

class ReportDoc(BaseDocTemplate):
    def __init__(self, filename, header_title: str, footer_text: str, all_landscape: bool = False, **kw):
        super().__init__(filename, pagesize=landscape(A4) if all_landscape else A4, **kw)
        self.header_title = header_title
        self.footer_text = footer_text
        self.current_chapter = ""
        self._heading_seq = 0
        pl, pr, pt, pb = PORTRAIT_MARGINS
        ll, lr, lt, lb = LANDSCAPE_MARGINS
        lw, lh = landscape(A4)
        templates = [
            PageTemplate(id="cover", frames=[Frame(pl, pb, A4[0] - pl - pr, A4[1] - pt - pb, id="cover")],
                         pagesize=A4, onPage=self._cover_page),
            PageTemplate(id="portrait", frames=[Frame(pl, pb, A4[0] - pl - pr, A4[1] - pt - pb, id="p")],
                         pagesize=A4, onPageEnd=self._decorate),
            PageTemplate(id="landscape", frames=[Frame(ll, lb, lw - ll - lr, lh - lt - lb, id="l")],
                         pagesize=landscape(A4), onPageEnd=self._decorate),
        ]
        self.addPageTemplates(templates[2:] + templates[:2] if all_landscape else templates)

    @staticmethod
    def _cover_page(canv, doc):
        canv._fpms_no_footer = True
        w, h = A4
        canv.saveState()
        canv.setFillColor(NAVY)
        canv.rect(0, h - 3.2 * cm, w, 3.2 * cm, stroke=0, fill=1)
        canv.setFillColor(ACCENT)
        canv.rect(0, h - 3.45 * cm, w, 0.25 * cm, stroke=0, fill=1)
        canv.setFillColor(NAVY)
        canv.rect(0, 0, w, 1.4 * cm, stroke=0, fill=1)
        canv.restoreState()

    def _decorate(self, canv, doc):
        canv._fpms_no_footer = False
        w, h = canv._pagesize
        left, right = (LANDSCAPE_MARGINS[:2] if w > A4[0] else PORTRAIT_MARGINS[:2])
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
        self.notify("TOCEntry", (level, text, self.page, key))


# ---------------------------------------------------------------------- flowable builders

def heading(text: str, level: int, number: str) -> Paragraph:
    style = ST["h1" if level == 1 else "h2" if level == 2 else "h3"]
    label = f"{number}  {text}" if number else text
    p = Paragraph(inline(label), style)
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


class ArchitectureFigure(Flowable):
    def __init__(self, width: float):
        super().__init__()
        self.width = width
        self.height = 9.2 * cm

    def wrap(self, *args):
        return self.width, self.height

    def draw(self):
        d = Drawing(self.width, self.height)
        layers = [
            ("Presentation", "Customer portal & Administration portal (HTML, CSS, JavaScript)", colors.HexColor("#E3F2FD")),
            ("Security", "JwtAuthenticationFilter \u2022 Spring Security \u2022 @PreAuthorize role / permission checks", colors.HexColor("#FFF3E0")),
            ("Web / REST", "PublicController \u2022 AuthController \u2022 CustomerController \u2022 AdminController", colors.HexColor("#E8F5E9")),
            ("Service", "Booking \u2022 Pricing \u2022 Availability \u2022 Pitch \u2022 Schedule \u2022 Payment \u2022 Report \u2022 Auth \u2022 Notification", colors.HexColor("#F3E5F5")),
            ("Persistence", "Spring Data JPA repositories \u2022 Hibernate \u2022 Flyway migrations", colors.HexColor("#E0F7FA")),
            ("Database", "PostgreSQL (production) \u2022 H2 PostgreSQL mode (tests)", colors.HexColor("#ECEFF1")),
        ]
        box_h, gap = 1.1 * cm, 0.42 * cm
        y = self.height - box_h
        label_w = 3.0 * cm
        for name, desc, fill in layers:
            d.add(Rect(0, y, label_w, box_h, fillColor=NAVY, strokeColor=NAVY))
            d.add(String(label_w / 2, y + box_h / 2 - 3.5, name, fontName=SANS_B, fontSize=9.5, fillColor=colors.white,
                         textAnchor="middle"))
            d.add(Rect(label_w, y, self.width - label_w, box_h, fillColor=fill, strokeColor=GRID))
            d.add(String(label_w + 8, y + box_h / 2 - 3.2, desc, fontName=SANS, fontSize=8.6, fillColor=colors.black))
            if y - gap > 0:
                x = label_w / 2
                d.add(Line(x, y, x, y - gap, strokeColor=NAVY, strokeWidth=1.2))
                d.add(Line(x - 3, y - gap + 4, x, y - gap, strokeColor=NAVY, strokeWidth=1.2))
                d.add(Line(x + 3, y - gap + 4, x, y - gap, strokeColor=NAVY, strokeWidth=1.2))
            y -= box_h + gap
        d.drawOn(self.canv, 0, 0)


class ErdFigure(Flowable):
    """Entity-relationship diagram drawn from the entity grid and relation list of the document model."""
    COLS = 3
    HEADER_H = 0.55 * cm
    LINE_H = 0.37 * cm
    ROW_GAP = 1.6 * cm

    def __init__(self, width: float, data: dict):
        super().__init__()
        self.width = width
        self.entities = data["entities"]
        self.relations = data["relations"]
        rows = max(r for _, r, _ in self.entities.values()) + 1
        self.row_h = [self.HEADER_H + self.LINE_H * max(len(f) for _, r, f in self.entities.values() if r == row) + 0.15 * cm
                      for row in range(rows)]
        self.height = sum(self.row_h) + self.ROW_GAP * (rows - 1)
        self.box_w = width * 0.285
        self.col_gap = (width - self.COLS * self.box_w) / (self.COLS - 1)

    def wrap(self, *args):
        return self.width, self.height

    def box(self, name: str) -> tuple:
        col, row, fields = self.entities[name]
        x = col * (self.box_w + self.col_gap)
        top = self.height - sum(self.row_h[:row]) - self.ROW_GAP * row
        h = self.HEADER_H + self.LINE_H * len(fields) + 0.15 * cm
        return x, top - h, self.box_w, h

    @staticmethod
    def edge_point(rect: tuple, tx: float, ty: float) -> tuple:
        x, y, w, h = rect
        cx, cy = x + w / 2, y + h / 2
        dx, dy = tx - cx, ty - cy
        scale = min(w / 2 / abs(dx) if dx else float("inf"), h / 2 / abs(dy) if dy else float("inf"))
        return cx + dx * scale, cy + dy * scale

    def draw(self):
        d = Drawing(self.width, self.height)
        for a, b, card_a, card_b, _ in self.relations:
            ra, rb = self.box(a), self.box(b)
            ca = (ra[0] + ra[2] / 2, ra[1] + ra[3] / 2)
            cb = (rb[0] + rb[2] / 2, rb[1] + rb[3] / 2)
            pa, pb = self.edge_point(ra, *cb), self.edge_point(rb, *ca)
            d.add(Line(pa[0], pa[1], pb[0], pb[1], strokeColor=NAVY, strokeWidth=0.9))
            length = max(((pb[0] - pa[0]) ** 2 + (pb[1] - pa[1]) ** 2) ** 0.5, 1)
            ux, uy = (pb[0] - pa[0]) / length, (pb[1] - pa[1]) / length
            nx, ny = (-uy, ux) if ux >= 0 else (uy, -ux)
            horizontal = abs(ux) > 0.9
            for (px, py), sign, text in ((pa, 1, card_a), (pb, -1, card_b)):
                if horizontal:
                    lx, ly = px + sign * ux * 0.12 * cm, py + (0.2 * cm if sign > 0 else -0.42 * cm)
                    anchor = "start" if sign * ux > 0 else "end"
                else:
                    lx, ly = px + sign * ux * 0.5 * cm + nx * 0.22 * cm, py + sign * uy * 0.5 * cm + ny * 0.22 * cm
                    anchor = "middle"
                d.add(String(lx, ly - 2.5, text, fontName=SANS_B, fontSize=6.8, fillColor=ACCENT, textAnchor=anchor))
        for name, (_, _, fields) in self.entities.items():
            x, y, w, h = self.box(name)
            standalone = name.startswith("(")
            d.add(Rect(x, y, w, h, fillColor=colors.white, strokeColor=NAVY, strokeWidth=0.8,
                       strokeDashArray=[3, 2] if standalone else None))
            d.add(Rect(x, y + h - self.HEADER_H, w, self.HEADER_H, fillColor=GRID if standalone else NAVY, strokeColor=NAVY,
                       strokeWidth=0.8))
            d.add(String(x + w / 2, y + h - self.HEADER_H + 0.17 * cm, name, fontName=SANS_B, fontSize=7.6,
                         fillColor=NAVY if standalone else colors.white, textAnchor="middle"))
            for i, f in enumerate(fields):
                key = f.split(" ", 1)[0] if f.startswith(("PK", "FK")) else ""
                fy = y + h - self.HEADER_H - (i + 1) * self.LINE_H + 0.06 * cm
                if key:
                    d.add(String(x + 0.15 * cm, fy, key, fontName=SANS_B, fontSize=6.3, fillColor=ACCENT))
                    d.add(String(x + 1.15 * cm, fy, f[len(key) + 1:], fontName=SANS, fontSize=6.9, fillColor=colors.black))
                else:
                    d.add(String(x + (0.15 * cm if standalone else 1.15 * cm), fy, f, fontName=SANS, fontSize=6.9,
                                 fillColor=colors.black))
        d.drawOn(self.canv, 0, 0)


def screenshot(path: str, width: float, max_height: float) -> Image:
    iw, ih = ImageReader(path).getSize()
    scale = min(width / iw, max_height / ih)
    img = Image(path, width=iw * scale, height=ih * scale)
    img.hAlign = "CENTER"
    return img


def coverage_chart(data: dict, width: float) -> Drawing:
    packages = data["packages"]
    height = max(6 * cm, (len(packages) * 0.95 + 2.2) * cm)
    d = Drawing(width, height)
    chart = HorizontalBarChart()
    chart.x = 3.2 * cm
    chart.y = 1.3 * cm
    chart.width = width - 4.2 * cm
    chart.height = height - 2.2 * cm
    chart.data = [[p[1] for p in packages], [p[2] for p in packages]]
    chart.categoryAxis.categoryNames = [p[0] for p in packages]
    chart.categoryAxis.labels.fontName = SANS
    chart.categoryAxis.labels.fontSize = 8
    chart.valueAxis.valueMin = 0
    chart.valueAxis.valueMax = 100
    chart.valueAxis.valueStep = 10
    chart.valueAxis.labels.fontName = SANS
    chart.valueAxis.labels.fontSize = 7.5
    chart.bars[0].fillColor = NAVY
    chart.bars[1].fillColor = ACCENT
    chart.barSpacing = 1
    chart.groupSpacing = 6
    d.add(chart)
    for threshold, color in ((80, colors.HexColor("#1565C0")), (75, colors.HexColor("#E65100"))):
        x = chart.x + chart.width * threshold / 100
        d.add(Line(x, chart.y, x, chart.y + chart.height, strokeColor=color, strokeWidth=0.8, strokeDashArray=[3, 2]))
    legend = Legend()
    legend.x = chart.x
    legend.y = 0.45 * cm
    legend.alignment = "right"
    legend.columnMaximum = 1
    legend.fontName = SANS
    legend.fontSize = 8
    legend.colorNamePairs = [(NAVY, "Line coverage %"), (ACCENT, "Branch coverage %"),
                             (colors.HexColor("#1565C0"), "80% line threshold"), (colors.HexColor("#E65100"), "75% branch threshold")]
    legend.dx = legend.dy = 7
    legend.deltax = 95
    d.add(legend)
    return d


# ---------------------------------------------------------------------- main entry

def render(blocks: list, out_path: Path | BinaryIO, header_title: str, footer_text: str, *,
           numbered: bool = True, all_landscape: bool = False) -> None:
    filename = str(out_path) if isinstance(out_path, Path) else out_path
    doc = ReportDoc(filename, header_title=header_title, footer_text=footer_text, all_landscape=all_landscape,
                    title=header_title, author="Football Pitch Management System team",
                    subject="Software Requirements, BDD Specification and Testing Report")
    portrait_w = A4[0] - PORTRAIT_MARGINS[0] - PORTRAIT_MARGINS[1] - 12
    landscape_w = landscape(A4)[0] - LANDSCAPE_MARGINS[0] - LANDSCAPE_MARGINS[1] - 12
    story = []
    is_landscape = all_landscape
    chapter = 0
    section = 0
    started = False

    for idx, b in enumerate(blocks):
        nxt = blocks[idx + 1] if idx + 1 < len(blocks) else None
        width = landscape_w if is_landscape else portrait_w
        if isinstance(b, m.Cover):
            story.append(NextPageTemplate("cover"))
            story.append(Spacer(1, 3.2 * cm))
            story.append(Paragraph(inline(b.title), ST["cover_title"]))
            story.append(Spacer(1, 0.5 * cm))
            story.append(Paragraph(inline(b.subtitle), ST["cover_sub"]))
            story.append(Spacer(1, 1.6 * cm))
            for label, value in b.lines:
                story.append(Paragraph(f"<b>{inline(label)}:</b> {inline(value)}", ST["cover_line"]))
            story.append(Spacer(1, 0.8 * cm))
            story.append(Paragraph("<b>Team members</b>", ST["cover_line"]))
            for member in b.team:
                story.append(Paragraph(inline(member), ST["cover_line"]))
            story.append(Spacer(1, 1.6 * cm))
            story.append(Paragraph(inline(b.note), ST["note"]))
            story.append(NextPageTemplate("portrait"))
            story.append(PageBreak())
        elif isinstance(b, m.Toc):
            story.append(Paragraph("Table of Contents", ST["h1"]))
            toc = TableOfContents()
            toc.levelStyles = [ST["toc1"], ST["toc2"]]
            toc.dotsMinLevel = 0
            story.append(toc)
            started = True
        elif isinstance(b, m.Orientation):
            if b.landscape != is_landscape or b.landscape:
                story.append(NextPageTemplate("landscape" if b.landscape else "portrait"))
                story.append(PageBreak())
                is_landscape = b.landscape
            elif started:
                story.append(PageBreak())
        elif isinstance(b, m.PageBreak):
            story.append(PageBreak())
        elif isinstance(b, m.Heading):
            if b.level == 1:
                chapter += 1
                section = 0
                if not b.text.startswith("Appendix") and story and not isinstance(story[-1], PageBreak):
                    story.append(PageBreak())
                elif b.text.startswith("Appendix"):
                    story.append(PageBreak())
                number = f"{chapter}" if numbered and not b.text.startswith("Appendix") else ""
                story.append(heading(b.text, 1, number))
            elif b.level == 2:
                section += 1
                story.append(CondPageBreak((5.5 if isinstance(nxt, m.Table) else 3.2) * cm))
                story.append(heading(b.text, 2, f"{chapter}.{section}" if numbered else ""))
            elif isinstance(nxt, m.Code):
                story.append(CondPageBreak(3.2 * cm))
                story.append(Paragraph(inline(b.text), ParagraphStyle("code_heading", parent=ST["h3"], keepWithNext=0)))
            else:
                story.append(heading(b.text, 3, ""))
        elif isinstance(b, m.Para):
            story.append(Paragraph(inline(b.text), ST.get(b.style, ST["body"])))
        elif isinstance(b, m.Bullets):
            for item in b.items:
                story.append(Paragraph(inline(item), ST["bullet"], bulletText="\u2022"))
            story.append(Spacer(1, 5))
        elif isinstance(b, m.KeyValue):
            story.extend(build_kv(b, width))
        elif isinstance(b, m.Table):
            story.extend(build_table(b, width, follows_heading=isinstance(blocks[idx - 1], m.Heading)))
        elif isinstance(b, m.Code):
            chars = int((width - 14) / pdfmetrics.stringWidth("M", MONO_B, ST["code"].fontSize))
            story.extend(build_code(b, chars))
        elif isinstance(b, m.Figure):
            if b.kind == "architecture":
                story.append(KeepTogether([ArchitectureFigure(width), Spacer(1, 4), Paragraph(inline(b.caption), ST["caption"])]))
            elif b.kind == "coverage":
                story.append(KeepTogether([coverage_chart(b.data, width), Paragraph(inline(b.caption), ST["caption"])]))
            elif b.kind == "erd":
                story.append(KeepTogether([ErdFigure(width, b.data), Spacer(1, 4), Paragraph(inline(b.caption), ST["caption"])]))
            elif b.kind == "image":
                img = screenshot(b.data["path"], width, 10.5 * cm)
                frame = Table([[img]], colWidths=[img.drawWidth + 2], hAlign="CENTER",
                              style=TableStyle([("BOX", (0, 0), (-1, -1), 0.5, GRID),
                                                ("LEFTPADDING", (0, 0), (-1, -1), 1), ("RIGHTPADDING", (0, 0), (-1, -1), 1),
                                                ("TOPPADDING", (0, 0), (-1, -1), 1), ("BOTTOMPADDING", (0, 0), (-1, -1), 1)]))
                story.append(KeepTogether([frame, Paragraph(inline(b.caption), ST["caption"])]))
            story.append(Spacer(1, 8))

    doc.multiBuild(story, canvasmaker=NumberedCanvas)
