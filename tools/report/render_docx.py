"""Renders the document model to an editable Word document (python-docx)."""
from __future__ import annotations

import re
from pathlib import Path

from docx import Document
from docx.enum.section import WD_ORIENT, WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

import model as m

NAVY = RGBColor(0x14, 0x36, 0x5D)
RESULT_COLORS = {"pass": RGBColor(0x1B, 0x5E, 0x20), "passed": RGBColor(0x1B, 0x5E, 0x20), "met": RGBColor(0x1B, 0x5E, 0x20),
                 "fail": RGBColor(0xB7, 0x1C, 0x1C), "failed": RGBColor(0xB7, 0x1C, 0x1C), "not met": RGBColor(0xB7, 0x1C, 0x1C),
                 "not run": RGBColor(0x6D, 0x6D, 0x6D)}


def add_runs(paragraph, text: str, size: float | None = None, font: str | None = None, color=None):
    for i, part in enumerate(re.split(r"\*\*(.+?)\*\*", str(text))):
        if not part:
            continue
        run = paragraph.add_run(part)
        run.bold = i % 2 == 1
        if size:
            run.font.size = Pt(size)
        if font:
            run.font.name = font
            run._element.rPr.rFonts.set(qn("w:eastAsia"), font)
        if color is not None:
            run.font.color.rgb = color
    return paragraph


def add_field(paragraph, instruction: str):
    run = paragraph.add_run()
    begin = OxmlElement("w:fldChar")
    begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = instruction
    sep = OxmlElement("w:fldChar")
    sep.set(qn("w:fldCharType"), "separate")
    txt = OxmlElement("w:t")
    txt.text = "Right-click and choose Update Field to build the table of contents." if instruction.startswith("TOC") else "1"
    end = OxmlElement("w:fldChar")
    end.set(qn("w:fldCharType"), "end")
    for el in (begin, instr, sep, txt, end):
        run._r.append(el)


def shade(cell, hex_fill: str):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), hex_fill)
    tc_pr.append(shd)


def repeat_header(row):
    tr_pr = row._tr.get_or_add_trPr()
    el = OxmlElement("w:tblHeader")
    el.set(qn("w:val"), "true")
    tr_pr.append(el)


def set_orientation(section, landscape: bool):
    w, h = Cm(21.0), Cm(29.7)
    section.orientation = WD_ORIENT.LANDSCAPE if landscape else WD_ORIENT.PORTRAIT
    section.page_width, section.page_height = (h, w) if landscape else (w, h)
    margin = Cm(1.5) if landscape else Cm(2.2)
    section.left_margin = section.right_margin = margin
    section.top_margin = Cm(2.2)
    section.bottom_margin = Cm(2.0)


def decorate(section, header_title: str, footer_text: str):
    section.header.is_linked_to_previous = False
    section.footer.is_linked_to_previous = False
    hp = section.header.paragraphs[0]
    hp.text = ""
    add_runs(hp, header_title, size=8.5, color=NAVY)
    fp = section.footer.paragraphs[0]
    fp.text = ""
    add_runs(fp, footer_text + "    Page ", size=8)
    add_field(fp, "PAGE")
    fp.alignment = WD_ALIGN_PARAGRAPH.LEFT


def render(blocks: list, out_path: Path, header_title: str, footer_text: str) -> None:
    doc = Document()
    normal = doc.styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(11)
    for lvl, size in ((1, 16), (2, 13), (3, 11)):
        st = doc.styles[f"Heading {lvl}"]
        st.font.name = "Arial"
        st.font.size = Pt(size)
        st.font.color.rgb = NAVY
    set_orientation(doc.sections[0], False)
    is_landscape = False
    chapter = section_no = 0
    just_broke = True

    for b in blocks:
        width_cm = 26.7 if is_landscape else 16.6
        if isinstance(b, m.Cover):
            for _ in range(5):
                doc.add_paragraph()
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            add_runs(p, f"**{b.title}**", size=26, font="Arial", color=NAVY)
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            add_runs(p, b.subtitle, size=15)
            doc.add_paragraph()
            for label, value in b.lines:
                p = doc.add_paragraph()
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                add_runs(p, f"**{label}:** {value}", size=12)
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            add_runs(p, "**Team members**", size=12)
            for member in b.team:
                p = doc.add_paragraph()
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                add_runs(p, member, size=12)
            doc.add_paragraph()
            add_runs(doc.add_paragraph(), b.note, size=9.5)
            sec = doc.add_section(WD_SECTION.NEW_PAGE)
            set_orientation(sec, False)
            decorate(sec, header_title, footer_text)
            just_broke = True
            continue
        elif isinstance(b, m.Toc):
            doc.add_heading("Table of Contents", level=1)
            add_field(doc.add_paragraph(), 'TOC \\o "1-2" \\h \\z \\u')
        elif isinstance(b, m.Orientation):
            sec = doc.add_section(WD_SECTION.NEW_PAGE)
            set_orientation(sec, b.landscape)
            decorate(sec, header_title, footer_text)
            is_landscape = b.landscape
            just_broke = True
            continue
        elif isinstance(b, m.PageBreak):
            doc.add_paragraph().add_run().add_break(WD_BREAK.PAGE)
            just_broke = True
            continue
        elif isinstance(b, m.Heading):
            if b.level == 1:
                chapter += 1
                section_no = 0
                if not just_broke:
                    doc.add_paragraph().add_run().add_break(WD_BREAK.PAGE)
                label = b.text if b.text.startswith("Appendix") else f"{chapter}  {b.text}"
                doc.add_heading(label, level=1)
            elif b.level == 2:
                section_no += 1
                doc.add_heading(f"{chapter}.{section_no}  {b.text}", level=2)
            else:
                doc.add_heading(b.text, level=3)
        elif isinstance(b, m.Para):
            p = doc.add_paragraph()
            add_runs(p, b.text, size=9.5 if b.style in ("note", "small") else None)
        elif isinstance(b, m.Bullets):
            for item in b.items:
                add_runs(doc.add_paragraph(style="List Bullet"), item)
        elif isinstance(b, m.KeyValue):
            table = doc.add_table(rows=0, cols=2)
            table.style = "Table Grid"
            for key, value in b.rows:
                cells = table.add_row().cells
                add_runs(cells[0].paragraphs[0], f"**{key}**", size=9.5, color=NAVY)
                shade(cells[0], "EEF3F8")
                if isinstance(value, list):
                    cells[1].paragraphs[0].text = ""
                    for i, v in enumerate(value):
                        par = cells[1].paragraphs[0] if i == 0 else cells[1].add_paragraph()
                        add_runs(par, "\u2022 " + v, size=10)
                else:
                    add_runs(cells[1].paragraphs[0], value, size=10)
            for row in table.rows:
                row.cells[0].width = Cm(width_cm * 0.24)
                row.cells[1].width = Cm(width_cm * 0.76)
            doc.add_paragraph()
        elif isinstance(b, m.Table):
            cap = doc.add_paragraph()
            add_runs(cap, f"**{b.caption}**", size=9.5, color=NAVY)
            cap.paragraph_format.keep_with_next = True
            table = doc.add_table(rows=1, cols=len(b.headers))
            table.style = "Table Grid"
            table.alignment = WD_TABLE_ALIGNMENT.LEFT
            total = sum(b.widths)
            widths = [Cm(width_cm * w / total) for w in b.widths]
            for i, h in enumerate(b.headers):
                cell = table.rows[0].cells[i]
                add_runs(cell.paragraphs[0], f"**{h}**", size=8, color=RGBColor(0xFF, 0xFF, 0xFF))
                shade(cell, "14365D")
            repeat_header(table.rows[0])
            for row in b.rows:
                cells = table.add_row().cells
                for i, value in enumerate(row):
                    color = RESULT_COLORS.get(str(value).strip().lower()) if b.result_col == i else None
                    add_runs(cells[i].paragraphs[0], f"**{value}**" if color is not None else value, size=7.5, color=color)
            for row in table.rows:
                for i, w in enumerate(widths):
                    row.cells[i].width = w
            if b.note:
                add_runs(doc.add_paragraph(), b.note, size=8.5)
            else:
                doc.add_paragraph()
        elif isinstance(b, m.Code):
            for line in b.text.splitlines():
                p = doc.add_paragraph()
                p.paragraph_format.space_after = Pt(0)
                p.paragraph_format.space_before = Pt(0)
                add_runs(p, line.replace("**", "") or " ", size=8, font="Consolas")
            doc.add_paragraph()
        elif isinstance(b, m.Figure):
            if b.kind == "architecture":
                layers = ["Presentation: customer and administration portals (HTML, CSS, JavaScript)",
                          "Security: JWT authentication filter, Spring Security, role and permission checks",
                          "Web / REST: Public, Auth, Customer and Admin controllers",
                          "Service: booking, pricing, availability, pitch, schedule, payment, report, auth, notification",
                          "Persistence: Spring Data JPA repositories, Hibernate, Flyway",
                          "Database: PostgreSQL (production), H2 PostgreSQL mode (tests)"]
                table = doc.add_table(rows=0, cols=1)
                table.style = "Table Grid"
                for layer in layers:
                    cell = table.add_row().cells[0]
                    add_runs(cell.paragraphs[0], layer, size=9.5)
                    shade(cell, "EEF3F8")
            elif b.kind == "erd":
                table = doc.add_table(rows=1, cols=2)
                table.style = "Table Grid"
                for i, h in enumerate(("Table", "Main columns")):
                    add_runs(table.rows[0].cells[i].paragraphs[0], f"**{h}**", size=8.5)
                for name, (_, _, fields) in b.data["entities"].items():
                    cells = table.add_row().cells
                    add_runs(cells[0].paragraphs[0], f"**{name}**", size=8.5)
                    add_runs(cells[1].paragraphs[0], ", ".join(fields), size=8.5)
                doc.add_paragraph()
                table = doc.add_table(rows=1, cols=4)
                table.style = "Table Grid"
                for i, h in enumerate(("From", "Relationship", "To", "Cardinality")):
                    add_runs(table.rows[0].cells[i].paragraphs[0], f"**{h}**", size=8.5)
                for a, rel_b, card_a, card_b, meaning in b.data["relations"]:
                    cells = table.add_row().cells
                    for i, v in enumerate((a, meaning, rel_b, f"{card_a} : {card_b}")):
                        add_runs(cells[i].paragraphs[0], v, size=8.5)
            elif b.kind == "image":
                doc.add_picture(b.data["path"], width=Cm(min(width_cm, 16.0)))
                doc.paragraphs[-1].alignment = WD_ALIGN_PARAGRAPH.CENTER
            elif b.kind == "coverage":
                table = doc.add_table(rows=1, cols=3)
                table.style = "Table Grid"
                for i, h in enumerate(("Package", "Line %", "Branch %")):
                    add_runs(table.rows[0].cells[i].paragraphs[0], f"**{h}**", size=8.5)
                for name, line, branch in b.data["packages"]:
                    cells = table.add_row().cells
                    for i, v in enumerate((name, f"{line:.1f}", f"{branch:.1f}")):
                        add_runs(cells[i].paragraphs[0], v, size=8.5)
            cap = doc.add_paragraph()
            add_runs(cap, f"**{b.caption}**", size=9.5, color=NAVY)
        just_broke = False

    settings = doc.settings.element
    update = OxmlElement("w:updateFields")
    update.set(qn("w:val"), "true")
    settings.append(update)
    doc.core_properties.title = header_title
    doc.save(str(out_path))
