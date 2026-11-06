"""Loads the real test results (evidence log, Cucumber, Surefire, JaCoCo) and the Gherkin feature files.

Fresh results are read from ``target/`` and copied into ``docs/submission/results`` so that the report can be
regenerated later without re-running the tests. When ``target/`` has no results the snapshot is used instead.
Nothing is ever invented: a test case without recorded evidence is reported as "Not Run".
"""
from __future__ import annotations

import csv
import datetime as dt
import json
import re
import shutil
import xml.etree.ElementTree as ET
from collections import OrderedDict, defaultdict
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

    @property
    def result(self) -> str:
        if self.executions == 0:
            return "Not Run"
        return "Passed" if self.failed == 0 and self.passed == self.executions else "Failed"


@dataclass
class Feature:
    fr: str
    title: str
    narrative: list[str]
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
    jacoco: list | None       # jacoco csv rows
    planned_ids: dict         # fr -> kind -> set(ids)

    # ------------------------------------------------------------------ evidence helpers
    def rows(self, fr: str, kind: str) -> list[dict]:
        recorded = {r["id"]: r for r in self.evidence.get(fr, {}).get(kind, [])}
        for missing in self.planned_ids.get(fr, {}).get(kind, set()) - recorded.keys():
            recorded[missing] = {"id": missing, "condition": "See test source", "input": "-", "expected": "-",
                                 "actual": "Not Run", "pass": None, "test": "-", "requirement": fr, "kind": kind}
        return sorted(recorded.values(), key=lambda r: natural_key(r["id"]))

    def count(self, fr: str | None = None, kind: str | None = None, outcome: str | None = None) -> int:
        n = 0
        for f in ([fr] if fr else self.evidence.keys()):
            for k in ([kind] if kind else KINDS):
                for r in self.rows(f, k):
                    if outcome is None or outcome == result_label(r):
                        n += 1
        return n

    # ------------------------------------------------------------------ suite helpers
    def suite_totals(self, category: str | None = None) -> dict:
        t = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0, "time": 0.0, "classes": 0}
        for s in self.suites:
            if category is None or s["category"] == category:
                for k in ("tests", "failures", "errors", "skipped"):
                    t[k] += s[k]
                t["time"] += s["time"]
                t["classes"] += 1
        t["passed"] = t["tests"] - t["failures"] - t["errors"] - t["skipped"]
        return t

    # ------------------------------------------------------------------ coverage helpers
    def coverage_totals(self) -> dict | None:
        if not self.jacoco:
            return None
        totals = {}
        for counter in ("INSTRUCTION", "BRANCH", "LINE", "COMPLEXITY", "METHOD"):
            missed = sum(int(r[f"{counter}_MISSED"]) for r in self.jacoco)
            covered = sum(int(r[f"{counter}_COVERED"]) for r in self.jacoco)
            totals[counter] = (covered, missed + covered)
        return totals

    def coverage_by_package(self) -> list[tuple]:
        if not self.jacoco:
            return []
        agg = OrderedDict()
        for r in sorted(self.jacoco, key=lambda r: r["PACKAGE"]):
            a = agg.setdefault(r["PACKAGE"], [0, 0, 0, 0, 0])
            a[0] += int(r["LINE_COVERED"])
            a[1] += int(r["LINE_COVERED"]) + int(r["LINE_MISSED"])
            a[2] += int(r["BRANCH_COVERED"])
            a[3] += int(r["BRANCH_COVERED"]) + int(r["BRANCH_MISSED"])
            a[4] += 1
        return [(pkg, *vals) for pkg, vals in agg.items()]


def result_label(row: dict) -> str:
    if row.get("pass") is None:
        return "Not Run"
    return "Pass" if row["pass"] else "Fail"


def pct(covered: int, total: int) -> float:
    return 100.0 * covered / total if total else 0.0


# ---------------------------------------------------------------------- feature files

def parse_features() -> dict:
    features = {}
    for path in sorted(FEATURES.glob("*.feature")):
        text = path.read_text(encoding="utf-8")
        lines = text.splitlines()
        fr = next((m.group(1) for m in (re.search(r"@(FR-\d\d)", l) for l in lines) if m), path.stem[:5])
        title, narrative, scenarios = "", [], []
        in_narrative = False
        for i, raw in enumerate(lines, start=1):
            line = raw.strip()
            if line.startswith("Feature:"):
                title = line[len("Feature:"):].strip()
                in_narrative = True
            elif re.match(r"(Background|Scenario|Scenario Outline|Rule)\s*:", line):
                in_narrative = False
                m = re.match(r"(Scenario Outline|Scenario)\s*:\s*(.*)", line)
                if m:
                    scenarios.append(Scenario(name=m.group(2).strip(), keyword=m.group(1), line=i))
            elif in_narrative and line:
                narrative.append(line)
        features[fr] = Feature(fr=fr, title=title, narrative=narrative, text=text, path=path, scenarios=scenarios)
    return features


def apply_cucumber(features: dict, cucumber: list | None) -> None:
    if not cucumber:
        return
    for feat in cucumber:
        uri = feat.get("uri", "")
        fr_match = re.search(r"(FR-\d\d)", uri) or re.search(r"(FR-\d\d)", feat.get("name", ""))
        if not fr_match or fr_match.group(1) not in features:
            continue
        f = features[fr_match.group(1)]
        by_line = {s.line: s for s in f.scenarios}
        by_name = {s.name: s for s in f.scenarios}
        for el in feat.get("elements", []):
            if el.get("type") != "scenario":
                continue
            statuses = [st.get("result", {}).get("status") for st in el.get("steps", [])]
            statuses += [h.get("result", {}).get("status") for h in el.get("before", []) + el.get("after", [])]
            sc = by_name.get(el.get("name"))
            if sc is None:
                # Scenario outline examples carry the line of the example row; fall back to the closest outline above.
                candidates = [s for s in f.scenarios if s.line <= el.get("line", 0)]
                sc = candidates[-1] if candidates else None
            if sc is None:
                continue
            sc.executions += 1
            if statuses and all(s == "passed" for s in statuses):
                sc.passed += 1
            elif any(s == "failed" for s in statuses):
                sc.failed += 1


def summarize_cucumber(features: dict) -> dict:
    return {fr: [{"name": s.name, "keyword": s.keyword, "line": s.line, "executions": s.executions,
                  "passed": s.passed, "failed": s.failed} for s in f.scenarios] for fr, f in features.items()}


def apply_cucumber_snapshot(features: dict, snap: dict) -> None:
    for fr, scenarios in snap.items():
        if fr not in features:
            continue
        by_name = {s.name: s for s in features[fr].scenarios}
        for item in scenarios:
            s = by_name.get(item["name"])
            if s:
                s.executions, s.passed, s.failed = item["executions"], item["passed"], item["failed"]


# ---------------------------------------------------------------------- planned test ids

def planned_ids() -> dict:
    planned = defaultdict(lambda: defaultdict(set))
    prefix_kind = {v: k for k, v in ID_PREFIX.items()}
    for src in TEST_SOURCES.rglob("*.java"):
        for m in re.finditer(r'"(EP|BVA|SC|BC)-(\d\d)-(\d\d)"', src.read_text(encoding="utf-8")):
            planned[f"FR-{m.group(2)}"][prefix_kind[m.group(1)]].add(f"{m.group(1)}-{m.group(2)}-{m.group(3)}")
    return planned


# ---------------------------------------------------------------------- loading

def _read_evidence(path: Path) -> list[dict]:
    rows = OrderedDict()
    for line in path.read_text(encoding="utf-8").splitlines():
        if line.strip():
            r = json.loads(line)
            rows[(r["requirement"], r["kind"], r["id"])] = r      # last execution wins
    return list(rows.values())


def _group_evidence(rows: list[dict]) -> dict:
    grouped = defaultdict(lambda: defaultdict(list))
    for r in rows:
        grouped[r["requirement"]][r["kind"]].append(r)
    return grouped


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


def _read_surefire() -> tuple[list, dict]:
    suites, info, stamps = [], {}, []
    for xml in sorted((TARGET / "surefire-reports").glob("TEST-*.xml")):
        root = ET.parse(xml).getroot()
        name = root.get("name")
        suites.append({"name": name, "short": name.split(".")[-1], "category": _category(name),
                       "tests": int(root.get("tests", 0)), "failures": int(root.get("failures", 0)),
                       "errors": int(root.get("errors", 0)), "skipped": int(root.get("skipped", 0)),
                       "time": float(root.get("time", 0) or 0)})
        stamps.append(root.get("timestamp") or
                      dt.datetime.fromtimestamp(xml.stat().st_mtime).strftime("%Y-%m-%d %H:%M"))
        if not info:
            props = {p.get("name"): p.get("value") for p in root.iter("property")}
            info = {"java": f"{props.get('java.vendor', '')} {props.get('java.version', '')}".strip(),
                    "os": f"{props.get('os.name', '')} {props.get('os.version', '')}".strip()}
    if stamps:
        info["executed"] = max(stamps)
    return suites, info


def load() -> Results:
    evidence_file = TARGET / "test-evidence" / "evidence.jsonl"
    jacoco_file = TARGET / "site" / "jacoco" / "jacoco.csv"
    cucumber_file = TARGET / "cucumber-reports" / "cucumber.json"
    features = parse_features()
    planned = planned_ids()

    if evidence_file.exists() and (TARGET / "surefire-reports").exists():
        evidence_rows = _read_evidence(evidence_file)
        suites, info = _read_surefire()
        jacoco = list(csv.DictReader(jacoco_file.open(encoding="utf-8"))) if jacoco_file.exists() else None
        cucumber = json.loads(cucumber_file.read_text(encoding="utf-8")) if cucumber_file.exists() else None
        apply_cucumber(features, cucumber)
        info["generated"] = dt.datetime.now().strftime("%Y-%m-%d %H:%M")
        info["coverage_available"] = jacoco is not None
        info["cucumber_available"] = cucumber is not None

        SNAPSHOT.mkdir(parents=True, exist_ok=True)
        with (SNAPSHOT / "evidence.jsonl").open("w", encoding="utf-8", newline="\n") as fh:
            for r in sorted(evidence_rows, key=lambda r: (r["requirement"], KINDS.index(r["kind"]), natural_key(r["id"]))):
                fh.write(json.dumps(r, ensure_ascii=False) + "\n")
        if jacoco_file.exists():
            shutil.copyfile(jacoco_file, SNAPSHOT / "jacoco.csv")
        (SNAPSHOT / "surefire-summary.json").write_text(json.dumps(suites, indent=1), encoding="utf-8")
        (SNAPSHOT / "cucumber-summary.json").write_text(json.dumps(summarize_cucumber(features), indent=1), encoding="utf-8")
        (SNAPSHOT / "run-info.json").write_text(json.dumps(info, indent=1), encoding="utf-8")
        source = "target (fresh test run)"
    elif (SNAPSHOT / "evidence.jsonl").exists():
        evidence_rows = _read_evidence(SNAPSHOT / "evidence.jsonl")
        suites = json.loads((SNAPSHOT / "surefire-summary.json").read_text(encoding="utf-8"))
        jacoco = list(csv.DictReader((SNAPSHOT / "jacoco.csv").open(encoding="utf-8"))) if (SNAPSHOT / "jacoco.csv").exists() else None
        snap = SNAPSHOT / "cucumber-summary.json"
        if snap.exists():
            apply_cucumber_snapshot(features, json.loads(snap.read_text(encoding="utf-8")))
        info = json.loads((SNAPSHOT / "run-info.json").read_text(encoding="utf-8"))
        source = "docs/submission/results (snapshot of the last test run)"
    else:
        evidence_rows, suites, jacoco = [], [], None
        info = {"generated": dt.datetime.now().strftime("%Y-%m-%d %H:%M")}
        source = "no test results found - every test case is reported as Not Run"

    return Results(source=source, run_info=info, evidence=_group_evidence(evidence_rows), features=features,
                   suites=suites, jacoco=jacoco, planned_ids=planned)
