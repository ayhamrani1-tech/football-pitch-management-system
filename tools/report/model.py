"""Renderer-independent document model shared by the PDF and Markdown writers."""
from __future__ import annotations

from dataclasses import dataclass


@dataclass
class Heading:
    level: int             # 1 = title or requirement, 2 = section, 3 = subsection
    text: str


@dataclass
class Para:
    text: str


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


@dataclass
class Code:
    text: str


@dataclass
class PageBreak:
    pass
