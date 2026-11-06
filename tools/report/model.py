"""Renderer-independent document model shared by the PDF, DOCX and Markdown writers.

Inline text may contain **bold** markers; renderers translate them. Everything else is plain text.
"""
from __future__ import annotations

from dataclasses import dataclass, field


@dataclass
class Cover:
    title: str
    subtitle: str
    lines: list            # (label, value)
    team: list
    note: str


@dataclass
class Toc:
    pass


@dataclass
class Heading:
    level: int             # 1 = chapter, 2 = section, 3 = subsection (not in TOC)
    text: str


@dataclass
class Para:
    text: str
    style: str = "body"    # body | note | caption | small


@dataclass
class Bullets:
    items: list


@dataclass
class KeyValue:
    rows: list             # (key, value-or-list)


@dataclass
class Table:
    caption: str
    headers: list
    rows: list
    widths: list           # relative widths
    result_col: int | None = None
    note: str = ""
    compact: bool = True


@dataclass
class Code:
    text: str


@dataclass
class Orientation:
    landscape: bool


@dataclass
class PageBreak:
    pass


@dataclass
class Figure:
    kind: str              # architecture | coverage
    caption: str
    data: dict = field(default_factory=dict)
