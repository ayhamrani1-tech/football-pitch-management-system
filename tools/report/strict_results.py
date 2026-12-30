"""Load and reconcile the artifacts of one clean Maven verification run."""
from __future__ import annotations

import csv
import datetime as dt
import io
import json
import re
import xml.etree.ElementTree as ET
from collections import Counter, defaultdict
from pathlib import Path

from results import FEATURES, ID_PREFIX, KINDS, ROOT, SNAPSHOT, TARGET, TEST_SOURCES, Feature, Results, Scenario, _category

REQUIREMENTS = tuple(f"FR-{n:02}" for n in range(1, 21))
BDD_SUITE = "com.fpms.bdd.CucumberSuite"
CASE_ID = re.compile(r'"((?:EP|BVA|SC|BC)-\d{2}-\d{2})"')
DECLARATION = re.compile(r"(?m)^\s*(?:(?:public|private|protected|static|final)\s+)*void\s+(\w+)\s*\(")
COVERAGE = ("LINE", "BRANCH", "INSTRUCTION", "COMPLEXITY", "METHOD")


class EvidenceError(ValueError):
    """A missing, stale or contradictory report artifact."""


def require(condition: bool, message: str) -> None:
    if not condition:
        raise EvidenceError(message)


def timestamp(millis: int) -> str:
    return dt.datetime.fromtimestamp(millis / 1000, tz=dt.timezone.utc).isoformat(timespec="seconds")


def _read_sources() -> tuple[dict, dict, dict]:
    suites, planned, features = {}, {}, {}
    for path in sorted(TEST_SOURCES.rglob("*.java")):
        if not path.stem.endswith(("Test", "Tests", "CucumberSuite")):
            continue
        text = path.read_text(encoding="utf-8")
        if "@Test" not in text and "@Suite" not in text:
            continue
        package = re.search(r"(?m)^package ([\w.]+);", text)
        require(package is not None, f"Could not identify the Java package in {path.name}")
        name = f"{package.group(1)}.{path.stem}"
        suites[name] = path
        declarations = list(DECLARATION.finditer(text))
        for match in CASE_ID.finditer(text):
            ident = match.group(1)
            require(ident not in planned, f"Duplicate test case ID in Java sources: {ident}")
            method = next((x.group(1) for x in reversed(declarations) if x.start() < match.start()), None)
            require(method is not None, f"{ident} has no enclosing test method in {path.name}")
            planned[ident] = (name, method)
    for path in sorted(FEATURES.glob("*.feature")):
        text = path.read_text(encoding="utf-8")
        heading = re.search(r"(?m)^\s*Feature:\s*(FR-\d{2})\s+(.+)$", text)
        require(heading is not None, f"Cannot identify requirement in {path.name}")
        fr = heading.group(1)
        require(fr not in features and path.name.startswith(fr + "-"), f"Unexpected feature file: {path.name}")
        feature = Feature(fr, heading.group(0).strip().removeprefix("Feature:").strip(), [], text, path)
        for i, line in enumerate(text.splitlines(), 1):
            match = re.match(r"\s*(Scenario Outline|Scenario):\s*(.+)", line)
            if match:
                feature.scenarios.append(Scenario(match.group(2).strip(), match.group(1), i))
        require(bool(feature.scenarios), f"{path.name} has no scenarios")
        features[fr] = feature
    require(tuple(features) == REQUIREMENTS, "Expected exactly one current feature file for each of FR-01 through FR-20")
    require(bool(planned), "Could not identify test case IDs in the current Java test sources")
    return suites, planned, features


def _case_status(element: ET.Element) -> str:
    tags = {child.tag for child in element}
    require(len(tags & {"failure", "error", "skipped"}) <= 1, f"Conflicting Surefire verdicts: {element.get('name')}")
    return next((tag for tag in ("failure", "error", "skipped") if tag in tags), "passed")


def _read_surefire(files: list[Path], expected: dict) -> tuple[list, dict, dict, int]:
    suites, cases, processes, environments = [], {}, set(), set()
    require({f.stem.removeprefix("TEST-") for f in files} == expected.keys(),
            "Surefire XML does not contain exactly the current test suite set; run a full clean verify")
    for path in files:
        root = ET.parse(path).getroot()
        name = root.attrib["name"]
        require(name == path.stem.removeprefix("TEST-"), f"Mismatched Surefire identity: {path.name}")
        entries = [(item.attrib["name"], _case_status(item)) for item in root.findall("testcase")]
        counts = Counter(status for _, status in entries)
        expected_counts = (len(entries), counts["failure"], counts["error"], counts["skipped"])
        require(tuple(int(root.attrib[k]) for k in ("tests", "failures", "errors", "skipped")) == expected_counts,
                f"Surefire counters disagree with test cases in {path.name}")
        suites.append(dict(zip(("tests", "failures", "errors", "skipped"), expected_counts),
                           name=name, short=name.rsplit(".", 1)[-1],
                           category="bdd" if name == BDD_SUITE else "jupiter", time=float(root.attrib["time"])))
        cases[name] = entries
        props = {p.attrib["name"]: p.get("value", "") for p in root.findall("properties/property")}
        process = props.get("sun.java.command", "")
        require("surefirebooter-" in process, f"Cannot identify the Maven Surefire fork in {path.name}")
        processes.add(process)
        environments.add((props.get("java.vendor", ""), props.get("java.version", ""),
                          props.get("os.name", ""), props.get("os.version", ""),
                          _database(props)))
    require(len(processes) == 1 and len(environments) == 1,
            "Surefire XML is mixed across JVM forks or test environments; use a single clean verify with the project settings")
    vendor, version, os_name, os_version, database = environments.pop()
    fork = re.search(r"surefirebooter-(\d{17})", processes.pop())
    require(fork is not None, "Surefire fork does not contain a build timestamp")
    fork_local = dt.datetime.strptime(fork.group(1), "%Y%m%d%H%M%S%f")
    return suites, cases, {"java": f"{vendor} {version}".strip(), "os": f"{os_name} {os_version}".strip(),
                           "database": database}, int(fork_local.timestamp() * 1000)


def _database(props: dict) -> str:
    url = props.get("spring.datasource.url", "") or props.get("SPRING_DATASOURCE_URL", "")
    if url.startswith("jdbc:h2:mem:") and "MODE=POSTGRESQL" in url.upper():
        return "H2 in-memory, PostgreSQL compatibility mode (recorded JVM datasource)"
    if url.startswith("jdbc:postgresql:"):
        if props.get("fpms.test.postgresql") == "true":
            return "PostgreSQL in isolated verification mode (recorded JVM datasource and test flag)"
        return "PostgreSQL (recorded JVM datasource)"
    if url:
        return "Non-default datasource (JVM override; database type not established by the report)"
    return "H2 in-memory in PostgreSQL compatibility mode is the test-profile default; Surefire records no JVM datasource override"


def _scenarios(features: dict, path: Path, suite_cases: list) -> None:
    raw = json.loads(path.read_text(encoding="utf-8"))
    by_name = {f.path.name: f for f in features.values()}
    seen, recorded = set(), Counter()
    for item in raw:
        file_name = item["uri"].replace("\\", "/").rsplit("/", 1)[-1]
        require(file_name in by_name and file_name not in seen, f"Unexpected or duplicate Cucumber feature: {file_name}")
        seen.add(file_name)
        feature = by_name[file_name]
        require(item["name"] == feature.title, f"Cucumber feature title differs from source: {file_name}")
        source_lines = feature.text.splitlines()
        scenario_by_line = {}
        for i, scenario in enumerate(feature.scenarios):
            if scenario.keyword == "Scenario":
                scenario_by_line[scenario.line] = scenario
            else:
                end = feature.scenarios[i + 1].line - 1 if i + 1 < len(feature.scenarios) else len(source_lines)
                expect_table_header = None
                for line_no in range(scenario.line + 1, end + 1):
                    line = source_lines[line_no - 1].strip()
                    if line.startswith("Examples:"):
                        expect_table_header = True
                    elif line.startswith("|") and expect_table_header is not None:
                        if not expect_table_header:
                            scenario_by_line[line_no] = scenario
                        expect_table_header = False
        matched, background = set(), []
        for element in item["elements"]:
            statuses = [step["result"]["status"] for key in ("before", "steps", "after")
                        for step in element.get(key, [])]
            if element["type"] == "background":
                background.extend(statuses)
                continue
            require(element["type"] == "scenario", f"Unknown Cucumber element in {file_name}: {element['type']}")
            line_no = element["line"]
            require(line_no in scenario_by_line and line_no not in matched, f"Unexpected Cucumber case in {file_name}:{line_no}")
            matched.add(line_no)
            scenario = scenario_by_line[line_no]
            statuses = background + statuses
            background = []
            require(element["name"] == scenario.name and bool(statuses), f"Cucumber case differs from source: {file_name}:{line_no}")
            if all(status == "passed" for status in statuses):
                verdict = "passed"
            elif set(statuses) <= {"passed", "skipped"}:
                verdict = "skipped"
            else:
                verdict = "failed"
            scenario.executions += 1
            if verdict != "skipped":
                setattr(scenario, verdict, getattr(scenario, verdict) + 1)
            recorded[(f"{feature.title} - {scenario.name}", verdict)] += 1
        require(matched == scenario_by_line.keys() and all(s.executions for s in feature.scenarios),
                f"Cucumber JSON is incomplete for {file_name}")
    reported = Counter((re.sub(r" - Examples.*? - Example #\d+\.\d+$", "", name),
                        "failed" if status in ("failure", "error") else status)
                       for name, status in suite_cases)
    require(seen == by_name.keys() and recorded == reported, "Cucumber JSON and Surefire scenario results disagree")


def _read_evidence(path: Path, planned: dict, cases: dict) -> tuple[dict, dict, list]:
    evidence, plan, rows = defaultdict(lambda: defaultdict(list)), defaultdict(lambda: defaultdict(set)), []
    seen = set()
    matches = {name: defaultdict(list) for name in cases}
    for name, entries in cases.items():
        for method, status in entries:
            matches[name][method].append(status)
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        row = json.loads(line)
        ident = row["id"]
        require(ident in planned and ident not in seen, f"Unknown or repeated JSONL case {ident} on line {number}")
        seen.add(ident)
        prefix, fr_number, _ = ident.split("-")
        fr, kind = f"FR-{fr_number}", next(k for k in KINDS if ID_PREFIX[k] == prefix)
        name, method = planned[ident]
        verdicts = matches[name][method]
        require(fr in REQUIREMENTS and (row["requirement"], row["kind"], row["test"])
                == (fr, kind, f"{name.rsplit('.', 1)[-1]}.{method}"),
                f"Evidence does not match the declared requirement/technique/test method: {ident}")
        require(len(verdicts) == 1 and verdicts[0] != "skipped", f"{ident} has no matching executed Surefire method")
        require(all(isinstance(row[k], str) and row[k].strip() for k in ("condition", "input", "actual", "expected"))
                and type(row["pass"]) is bool, f"Invalid or missing recorded evidence fields: {ident}")
        require(row["pass"] or verdicts[0] != "passed", f"Evidence failure conflicts with Surefire pass: {ident}")
        row["suite_status"] = verdicts[0]
        evidence[fr][kind].append(row)
        rows.append(row)
        plan[fr][kind].add(ident)
    for ident in sorted(planned.keys() - seen):
        name, method = planned[ident]
        verdicts = matches[name][method]
        require(len(verdicts) == 1 and verdicts[0] != "passed",
                f"No JSONL evidence for {ident}; {name}.{method} passed or is missing from Surefire")
        prefix, fr_number, _ = ident.split("-")
        fr, kind = f"FR-{fr_number}", next(k for k in KINDS if ID_PREFIX[k] == prefix)
        evidence[fr][kind].append(dict(id=ident, requirement=fr, kind=kind, test=f"{name.rsplit('.', 1)[-1]}.{method}",
                                       condition="Evidence recorder not reached", input="Not recorded", expected="Not recorded",
                                       actual="No output recorded", suite_status=verdicts[0]))
        plan[fr][kind].add(ident)
    return evidence, plan, rows


def _coverage(csv_file: Path, xml_file: Path, minimum_millis: int, maximum_millis: int) -> list:
    report = ET.parse(xml_file).getroot()
    sessions = report.findall("sessioninfo")
    require(len(sessions) == 1, "JaCoCo XML must describe exactly one execution session")
    start, dump = (int(sessions[0].attrib[k]) for k in ("start", "dump"))
    require(minimum_millis <= start <= dump <= maximum_millis and abs(dump - maximum_millis) <= 5000,
            "JaCoCo session timestamps do not match the Surefire fork and execution data")
    with csv_file.open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream))
    require(bool(rows) and len({(row["PACKAGE"], row["CLASS"]) for row in rows}) == len(rows),
            "JaCoCo CSV omits coverage data or repeats classes")
    overall = {item.attrib["type"]: item for item in report.findall("counter")}
    for kind in COVERAGE:
        for column in ("MISSED", "COVERED"):
            values = [int(row[f"{kind}_{column}"]) for row in rows]
            require(all(n >= 0 for n in values) and overall.get(kind) is not None
                    and sum(values) == int(overall[kind].attrib[column.lower()]),
                    f"JaCoCo CSV and XML disagree on {kind} {column}")
    return rows


def load_fresh() -> tuple[Results, list]:
    jsonl = TARGET / "test-evidence" / "evidence.jsonl"
    cucumber = TARGET / "cucumber-reports" / "cucumber.json"
    csv_file, xml_file = (TARGET / "site" / "jacoco" / f"jacoco.{ext}" for ext in ("csv", "xml"))
    execution = TARGET / "jacoco.exec"
    xml_files = sorted((TARGET / "surefire-reports").glob("TEST-*.xml"))
    artifacts = [jsonl, cucumber, csv_file, xml_file, execution, *xml_files]
    missing = [p.relative_to(ROOT).as_posix() for p in artifacts if not p.is_file() or not p.stat().st_size]
    require(not missing and bool(xml_files), "Fresh runtime artifacts are missing or empty: "
            + ", ".join(missing + ([] if xml_files else ["target/surefire-reports/TEST-*.xml"])))
    file_stats = {p: (p.stat().st_mtime_ns, p.stat().st_size) for p in artifacts}
    current_inputs = [ROOT / "pom.xml", *(p for p in (ROOT / "src").rglob("*") if p.is_file())]
    latest_input = max(current_inputs, key=lambda p: p.stat().st_mtime_ns)
    require(min(t for t, _ in file_stats.values()) >= latest_input.stat().st_mtime_ns,
            f"Runtime artifacts predate {latest_input.relative_to(ROOT).as_posix()}")
    expected, planned, features = _read_sources()
    suites, cases, info, fork_millis = _read_surefire(xml_files, expected)
    ms = lambda p: file_stats[p][0] // 1_000_000
    evidence_suites = {name for name, _ in planned.values()}
    latest_evidence_suite = max(ms(p) for p in xml_files
                                if p.stem.removeprefix("TEST-") in evidence_suites)
    cucumber_suite = TARGET / "surefire-reports" / f"TEST-{BDD_SUITE}.xml"
    require(all(ms(p) >= fork_millis for p in [jsonl, cucumber, *xml_files])
            and max(ms(p) for p in [jsonl, cucumber, *xml_files]) <= ms(execution) + 1000
            and ms(jsonl) <= latest_evidence_suite + 1000
            and abs(ms(cucumber) - ms(cucumber_suite)) <= 5000
            and min(ms(csv_file), ms(xml_file)) >= ms(execution),
            "Runtime artifacts do not have the write order of one Maven verification run")
    _scenarios(features, cucumber, cases[BDD_SUITE])
    evidence, plan, rows = _read_evidence(jsonl, planned, cases)
    jacoco = _coverage(csv_file, xml_file, fork_millis, ms(execution))
    require(all((p.stat().st_mtime_ns, p.stat().st_size) == stamp for p, stamp in file_stats.items()),
            "The runtime artifacts were modified while loading; wait for Maven to finish")
    edge_cases = dict(cases["com.fpms.integration.BookingEngineEdgeCaseTest"])
    info["booking_verification"] = {
        "concurrent_overlaps": edge_cases["concurrentRequestsForDifferentOverlappingWindowsAdmitExactlyOne"],
        "concurrent_facility_block": edge_cases["facilityBlockAndConcurrentBookingCannotBothSucceed"],
        "postgresql_exclusion_constraint": edge_cases["postgresqlRejectsOverlapsAndKeepsTheOriginalAdjacentBooking"],
    }
    info.update(executed=timestamp(ms(execution)), generated=dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds"),
                coverage_available=True, cucumber_available=True)
    return Results("Fresh Maven runtime artifacts (target/)", info, evidence, features, suites, jacoco, plan), rows


def refresh_snapshot(res: Results, rows: list) -> None:
    """Refresh only the five pre-existing archival files; never use them as report input."""
    csv_buffer = io.StringIO(newline="")
    writer = csv.DictWriter(csv_buffer, fieldnames=list(res.jacoco[0]), lineterminator="\n")
    writer.writeheader()
    writer.writerows(res.jacoco)
    data = {
        "evidence.jsonl": "".join(json.dumps({k: v for k, v in row.items() if k != "suite_status"}, ensure_ascii=False) + "\n"
                                  for row in sorted(rows, key=lambda r: (r["requirement"], KINDS.index(r["kind"]), r["id"]))),
        "run-info.json": json.dumps(res.run_info, indent=1) + "\n",
        "surefire-summary.json": json.dumps([dict(suite, category=_category(suite["name"])) for suite in res.suites], indent=1) + "\n",
        "cucumber-summary.json": json.dumps(
            {fr: [vars(s) for s in feature.scenarios] for fr, feature in res.features.items()}, indent=1) + "\n",
        "jacoco.csv": csv_buffer.getvalue(),
    }
    require(all((SNAPSHOT / name).is_file() for name in data), "One or more existing snapshot files are missing")
    for name, text in data.items():
        temp = SNAPSHOT / (name + ".tmp")
        try:
            temp.write_text(text, encoding="utf-8", newline="\n")
            temp.replace(SNAPSHOT / name)
        finally:
            temp.unlink(missing_ok=True)
