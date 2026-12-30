"""Renders the document model to GitHub-flavoured Markdown."""
from __future__ import annotations

from html import escape
from pathlib import Path

import model as m


MERMAID_LEFT = {"1": "||", "0..1": "|o", "0..*": "}o"}
MERMAID_RIGHT = {"1": "||", "0..1": "o|", "0..*": "o{"}


def cell(value) -> str:
    return escape(str(value), quote=False).replace("\\", "\\\\").replace("|", "\\|").replace("\n", "<br>")


def render_blocks(blocks: list, numbered: bool = True) -> str:
    out: list[str] = []
    chapter = section = 0
    for b in blocks:
        if isinstance(b, m.Cover):
            out += [f"# {b.title}", "", f"**{b.subtitle}**", ""]
            out += [f"- **{label}:** {value}" for label, value in b.lines]
            out += ["- **Team members:** " + "; ".join(b.team), "", f"_{b.note}_", ""]
        elif isinstance(b, m.Toc):
            out += ["## Table of Contents", "", "_The PDF and DOCX versions contain a paginated table of contents._", ""]
        elif isinstance(b, m.Heading):
            if b.level == 1:
                chapter += 1
                section = 0
                prefix = f"{chapter}. " if numbered and not b.text.startswith("Appendix") else ""
                out += [f"{'#' if not numbered and chapter == 1 else '##'} {prefix}{b.text}", ""]
            elif b.level == 2:
                section += 1
                prefix = f"{chapter}.{section} " if numbered else ""
                out += [f"{'###' if numbered or chapter > 1 else '##'} {prefix}{b.text}", ""]
            else:
                out += [f"#### {b.text}", ""]
        elif isinstance(b, m.Para):
            out += [f"_{b.text}_" if b.style == "note" else b.text, ""]
        elif isinstance(b, m.Bullets):
            out += [f"- {i}" for i in b.items] + [""]
        elif isinstance(b, m.KeyValue):
            out += ["| Field | Value |", "|---|---|"]
            for key, value in b.rows:
                val = "<br>".join(f"\u2022 {cell(v)}" for v in value) if isinstance(value, list) else cell(value)
                out.append(f"| **{cell(key)}** | {val} |")
            out.append("")
        elif isinstance(b, m.Table):
            out += [f"**{b.caption}**", "", "| " + " | ".join(cell(h) for h in b.headers) + " |",
                    "|" + "|".join("---" for _ in b.headers) + "|"]
            out += ["| " + " | ".join(cell(v) for v in row) + " |" for row in b.rows]
            out.append("")
            if b.note:
                out += [f"_{b.note}_", ""]
        elif isinstance(b, m.Code):
            out += ["```gherkin", b.text, "```", ""]
        elif isinstance(b, m.Figure):
            if b.kind == "architecture":
                out += ["```", "Browser (customer portal, admin portal)", "        |  HTTPS / JSON",
                        "JwtAuthenticationFilter + Spring Security (roles, permissions)", "        |",
                        "REST controllers (Public, Auth, Customer, Admin)", "        |",
                        "Services (business rules, transactions)", "        |",
                        "Spring Data JPA repositories (Hibernate, Flyway)", "        |",
                        "PostgreSQL (production) / H2 PostgreSQL mode (tests)", "```", ""]
            elif b.kind == "erd":
                out += ["```mermaid", "erDiagram"]
                for a, rel_b, card_a, card_b, meaning in b.data["relations"]:
                    out.append(f'    {a} {MERMAID_LEFT[card_a]}--{MERMAID_RIGHT[card_b]} {rel_b} : "{meaning}"')
                for name, (_, _, fields) in b.data["entities"].items():
                    if name.startswith("("):
                        continue
                    out.append(f"    {name} {{")
                    for f in fields:
                        keys = [k for k in ("PK", "FK") if k in f.split(" ", 1)[0]]
                        col = f.split(" ", 1)[1] if keys else f
                        out.append(f"        string {col.split(' ')[0]}{' ' + ', '.join(keys) if keys else ''}")
                    out.append("    }")
                out += ["```", ""]
            elif b.kind == "image":
                out += [f"![{b.caption}]({b.data['rel']})", ""]
            elif b.kind == "coverage":
                out += ["| Package | Line % | Branch % |", "|---|---|---|"]
                out += [f"| {n} | {l:.1f} | {br:.1f} |" for n, l, br in b.data["packages"]]
                out.append("")
            out += [f"_{b.caption}_", ""]
    return "\n".join(out).rstrip() + "\n"


def render(blocks: list, out_path: Path, numbered: bool = True) -> None:
    out_path.write_text(render_blocks(blocks, numbered), encoding="utf-8", newline="\n")
