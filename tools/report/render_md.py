"""Renders the document model to GitHub-flavoured Markdown."""
from __future__ import annotations

from html import escape

import model as m


def cell(value) -> str:
    return escape(str(value), quote=False).replace("\\", "\\\\").replace("|", "\\|").replace("\n", "<br>")


def render_blocks(blocks: list) -> str:
    out: list[str] = []
    chapter = 0
    for b in blocks:
        if isinstance(b, m.Heading):
            if b.level == 1:
                chapter += 1
                out += [f"{'#' if chapter == 1 else '##'} {b.text}", ""]
            elif b.level == 2:
                out += [f"{'###' if chapter > 1 else '##'} {b.text}", ""]
            else:
                out += [f"#### {b.text}", ""]
        elif isinstance(b, m.Para):
            out += [b.text, ""]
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
    return "\n".join(out).rstrip() + "\n"
