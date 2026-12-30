"""Result model and aggregation helpers shared by the report generator."""
from __future__ import annotations

import re
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TARGET = ROOT / "target"
FEATURES = ROOT / "src" / "test" / "resources" / "features"
TEST_SOURCES = ROOT / "src" / "test" / "java"
SNAPSHOT = ROOT / "docs" / "submission" / "results"

KINDS = ("EP", "BVA", "STATEMENT", "BRANCH")
ID_PREFIX = {"EP": "EP", "BVA": "BVA", "STATEMENT": "SC", "BRANCH": "BC"}


def natural_key(text: str):
    return [int(t) if t.isdigit() else t for t in re.split(r"(\d+)", text)]


@dataclass
class Scenario:
    name: str
    keyword: str
    line: int
    executions: int = 0
    passed: int = 0
    failed: int = 0


@dataclass
class Feature:
    fr: str
    title: str
    text: str
    path: Path
    scenarios: list[Scenario] = field(default_factory=list)


@dataclass
class Results:
    source: str
    run_info: dict
    evidence: dict            # fr -> kind -> list[row]
    features: dict            # fr -> Feature
    suites: list              # surefire per class
    jacoco: list              # jacoco csv rows

    def rows(self, fr: str, kind: str) -> list[dict]:
        return sorted(self.evidence.get(fr, {}).get(kind, []), key=lambda r: natural_key(r["id"]))

    def suite_totals(self, category: str | None = None) -> dict:
        t = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
        for s in self.suites:
            if category is None or s["category"] == category:
                for k in t:
                    t[k] += s[k]
        t["passed"] = t["tests"] - t["failures"] - t["errors"] - t["skipped"]
        return t

    def coverage_totals(self) -> dict:
        totals = {}
        for counter in ("INSTRUCTION", "BRANCH", "LINE", "COMPLEXITY", "METHOD"):
            missed = sum(int(r[f"{counter}_MISSED"]) for r in self.jacoco)
            covered = sum(int(r[f"{counter}_COVERED"]) for r in self.jacoco)
            totals[counter] = (covered, missed + covered)
        return totals


def result_label(row: dict) -> str:
    if row.get("pass") is None:
        return "Not Run"
    return "Pass" if row["pass"] else "Fail"


def pct(covered: int, total: int) -> float:
    return 100.0 * covered / total if total else 0.0


def _category(name: str) -> str:
    if ".blackbox." in name:
        return "black-box"
    if name.endswith("WhiteBoxTest"):
        return "white-box"
    if name.endswith("CucumberSuite"):
        return "bdd"
    if ".e2e." in name:
        return "e2e"
    return "supporting"
