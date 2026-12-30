"""The final hand-in: measured results and the twenty requirement sections."""
from __future__ import annotations

import json
import re
import xml.etree.ElementTree as ET
from collections import Counter

from model import Code, Heading, KeyValue, PageBreak, Para, Table
from results import KINDS, ROOT, Results, pct, result_label
from strict_results import REQUIREMENTS, require

TITLE = "Football Pitch Management System Final Report"
COLUMNS = ["Test Case ID", "Input Condition", "Input", "Actual Output", "Expected Output"]
TABLE_TITLES = ("Equivalent Partition Test Cases", "2-BVA Test Cases", "Statement Coverage Test Cases",
                "Branch Coverage Test Cases")
NA_BOUNDARY = "Not Applicable — No meaningful input boundary exists for this requirement."
BLACK_WIDTHS = [1.80, 5.45, 4.65, 5.10, 4.70]
WHITE_WIDTHS = [1.90, 7.30, 3.80, 4.30, 4.30, 1.60]
PRIMARY_OWNER = (
    "ValidationRules", "AuthService", "ProfileService", "PitchService", "PitchService", "PitchService",
    "AvailabilityService", "BookingService", "PricingService", "AvailabilityService", "BookingService",
    "BookingService", "NotificationService", "PermissionService", "PitchService", "BookingService",
    "ScheduleService", "ScheduleService", "PaymentService", "ReportService",
)

# Translate the source-authored evidence label when it is a helper, shorthand, or a method on a different class.
TARGET_ALIASES = {
    1: {"register": "AuthService.register"},
    2: {"login guard": "AuthService.login", "constructor": "AuthService.AuthService",
        "JwtAuthenticationFilter": "JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate",
        "filter": "JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate",
        "JwtService": "JwtService.JwtService"},
    4: {"pitchSummary": "DtoMapper.pitchSummary"},
    5: {"browse -> isRequestedSlotFree": "PitchService.browse / PitchService.isRequestedSlotFree"},
    6: {"schedule": "PitchService.details", "rulesForPitch": "PricingService.rulesForPitch"},
    8: {"validateRules": "AvailabilityService.validateRules"},
    9: {"createRule/apply": "PricingService.createRule / PricingService.apply",
        "updateRule + deleteRule statements": "PricingService.updateRule / PricingService.deleteRule"},
    10: {"create": "BookingService.create"},
    13: {"list + unreadCount statements": "NotificationService.list / NotificationService.unreadCount"},
    14: {"AppUserPrincipal": "AppUserPrincipal.authorities / AppUserPrincipal.isStaff",
         **{k: f"UserAdminService.{k}" for k in ("createEmployee", "updateEmployee", "setStaffEnabled",
                                                "permissionsFor", "findStaff", "customers")}},
    15: {"store": "ImageStorageService.store", "store / matchesSignature": "ImageStorageService.store / ImageStorageService.matchesSignature",
         "matchesSignature": "ImageStorageService.matchesSignature", "deleteIfLocal": "ImageStorageService.deleteIfLocal",
         "ImageStorageService constructor": "ImageStorageService.ImageStorageService"},
    16: {"permissionService.require statement rejects staff without MANAGE_BOOKINGS": "BookingService.confirm / PermissionService.require",
         "search + get statements": "BookingService.search / BookingService.get",
         **{f"canTransitionTo {suffix}": "BookingStatus.canTransitionTo"
            for suffix in ("from PENDING", "from CONFIRMED", "default branch")}},
}
CASE_TARGETS = {"BC-02-08": "TokenRevocationService.revoke / TokenRevocationService.isRevoked",
                "BC-02-09": "TokenRevocationService.isRevoked",
                "BC-09-28": "PricingService.updateRule"}


def _validate_target(reference: str, java: dict, case_id: str) -> None:
    for member in reference.split(" / "):
        owner, method = member.split(".")
        require(owner in java and re.search(rf"(?m)^\s*(?:\w[\w<>,.\[\]? ]* )?{re.escape(method)}\s*\(", java[owner])
                is not None, f"{case_id} refers to an unknown Java method: {member}")


def white_target(number: int, row: dict, java: dict) -> str:
    # The source provides the description of the targeted statement/branch; use the actual owning class.
    label = row["condition"].split(":", 1)[0].strip().removesuffix("(required)")
    owner = PRIMARY_OWNER[number - 1]
    reference = CASE_TARGETS.get(row["id"]) or TARGET_ALIASES.get(number, {}).get(label)
    if reference is None:
        reference = " / ".join(method if "." in method else f"{owner}.{method}"
                               for method in label.split(" / "))
    _validate_target(reference, java, row["id"])
    return reference


def _label(row: dict) -> str:
    if row["suite_status"] == "skipped":
        return "Not Run"
    if row["suite_status"] in ("failure", "error"):
        return "Fail"
    return result_label(row)


def _case_table(res: Results, number: int, req: dict, index: int, java: dict) -> Table:
    kind, title = KINDS[index - 1], TABLE_TITLES[index - 1]
    fr = req["id"]
    cases = res.rows(fr, kind)
    white = kind in ("STATEMENT", "BRANCH")
    caption = f"Table {number}-{index}: {title}"
    headers = COLUMNS + (["Pass/Fail"] if white else [])
    widths = WHITE_WIDTHS if white else BLACK_WIDTHS
    no_boundary = req.get("no_boundary")
    if kind == "BVA" and no_boundary:
        require(not cases, f"{fr} declares no meaningful boundary, but BVA cases are present")
        return Table(caption, headers, [["—", NA_BOUNDARY, "—", "—", "—"]], widths, note=no_boundary)
    require(bool(cases), f"{fr} has no declared {kind} cases; an empty table is not evidence")
    body = []
    for row in cases:
        status = _label(row)
        condition = row["condition"]
        actual = row["actual"]
        if not white:
            actual = f"{status} — {actual}"
        elif row.get("pass") is not None:
            condition = f"{condition}\nMethod: {white_target(number, row, java)}\nTest: {row['test']}"
        else:
            condition = f"{condition}\nTest: {row['test']}"
        if row.get("pass") is True and status == "Fail":
            actual += " (recorded assertion passed; Surefire method failed)"
        body.append([row["id"], condition, row["input"], actual, row["expected"]] + ([status] if white else []))
    return Table(caption, headers, body, widths, result_col=5 if white else None)


def _requirement(res: Results, number: int, req: dict, java: dict) -> list:
    fr = req["id"]
    feature = res.features[fr]
    tests = sorted({row["test"].split(".")[0] for kind in KINDS for row in res.rows(fr, kind)})
    suite_rows = [f"{s.name}: {s.passed} pass, {s.failed} fail, {s.executions - s.passed - s.failed} skipped"
                  for s in feature.scenarios]
    return [
        PageBreak(),
        Heading(1, f"Requirement #{number}: Full Description in BDD Format"),
        Heading(2, f"{fr}: {req['title']}"),
        KeyValue([
            ("Actor(s)", req["actor"]),
            ("Description", req["description"]),
            ("Preconditions", req["preconditions"]),
            ("Expected rules", req["rules"]),
            ("Implementation mapping", "; ".join(req["implementation"])),
            ("Automated test mapping", "; ".join([f"CucumberSuite → {feature.path.name}", *tests])),
        ]),
        Heading(3, f"Gherkin — {feature.path.name}"),
        Code(feature.text.rstrip()),
        KeyValue([("Cucumber executions", suite_rows)]),
        *[_case_table(res, number, req, i, java) for i in range(1, 5)],
    ]


def _thresholds() -> dict:
    root = ET.parse(ROOT / "pom.xml").getroot()
    root_ns = {"m": root.tag.split("}")[0].removeprefix("{")}
    plugins = root.findall("m:build/m:plugins/m:plugin", root_ns)
    plugin = next(p for p in plugins if p.findtext("m:artifactId", namespaces=root_ns) == "jacoco-maven-plugin")
    return {item.findtext("m:counter", namespaces=root_ns):
            100 * float(item.findtext("m:minimum", namespaces=root_ns))
            for item in plugin.findall(".//m:limit", root_ns)}


def _summary(res: Results) -> list:
    recorded = Counter(_label(row) for fr in REQUIREMENTS for kind in KINDS for row in res.rows(fr, kind))
    coverage = res.coverage_totals()
    thresholds = _thresholds()
    rows = []
    for metric in ("LINE", "BRANCH"):
        covered, total = coverage[metric]
        require(total > 0, f"JaCoCo contains no measured {metric.lower()} coverage")
        percentage = pct(covered, total)
        rows.append([metric.title(), f"{covered:,}", f"{total - covered:,}", f"{total:,}", f"{percentage:.2f}%",
                     f"{thresholds[metric]:.2f}%", "Met" if percentage >= thresholds[metric] else "Not met"])
    counts = []
    for label, category in (("JUnit Jupiter tests", "jupiter"), ("Cucumber scenario/example executions", "bdd"),
                            ("Surefire total (JUnit Platform)", None)):
        suite = res.suite_totals(category)
        counts.append([label, *[str(n) for n in (suite["tests"], suite["passed"], suite["failures"] + suite["errors"],
                                                suite["errors"], suite["skipped"])]])
    db = res.run_info["database"]
    db_note = ("PostgreSQL is the application's deployment database. H2 compatibility mode does not execute "
               "the PostgreSQL-specific exclusion migration and is not proof of that database rule.")
    if db.startswith("PostgreSQL"):
        db_note = ("The runtime identifies a PostgreSQL test datasource. These totals describe the automated suite, "
                   "not a production database.")
    checks = res.run_info["booking_verification"]
    verdict = {"passed": "Pass", "failure": "Fail", "error": "Fail", "skipped": "Not Run"}
    booking_results = (f"Booking integrity (JUnit): simultaneous overlapping bookings — {verdict[checks['concurrent_overlaps']]}; "
                       f"concurrent booking versus a facility-wide block — {verdict[checks['concurrent_facility_block']]}; "
                       f"native PostgreSQL exclusion constraint (SQLSTATE 23P01) — {verdict[checks['postgresql_exclusion_constraint']]}.")
    blocks = [
        Heading(1, TITLE),
        Heading(2, "Test Execution and Coverage Summary"),
        KeyValue([("Execution completed (UTC)", res.run_info["executed"]), ("Evidence source", res.source),
                  ("Runtime", f"{res.run_info['java']} · {res.run_info['os']}"),
                  ("Database for integration and BDD tests", db)]),
        Para(db_note),
        Para(booking_results),
        Table("Surefire execution counts", ["Engine / suite", "Total", "Pass", "Fail", "Of which errors", "Skipped"],
              counts, [7, 1.6, 1.6, 1.6, 2.2, 1.6],
              note="Cucumber uses its own JUnit Platform engine. Each executed outline example counts separately; "
                   "Cucumber is included only once in the Surefire total."),
        Para(f"Documented case verdicts (Evidence JSONL reconciled with Surefire): {sum(recorded.values())} cases; "
             f"{recorded['Pass']} pass, {recorded['Fail']} fail, {recorded['Not Run']} not run. "
             "These are case IDs, not additional Surefire tests."),
        Table("Actual JaCoCo coverage", ["Counter", "Covered", "Missed", "Total", "Coverage", "Build minimum", "Status"],
              rows, [3, 2, 2, 2, 2.7, 2.7, 2], result_col=6,
              note="JaCoCo aggregates the instrumented application code from the same run. "
                   "The statement and branch tables identify tested paths; they do not imply full coverage."),
    ]
    for metric in ("LINE", "BRANCH"):
        column = f"{metric}_MISSED"
        worst = sorted(res.jacoco, key=lambda r: (-int(r[column]), r["PACKAGE"], r["CLASS"]))[:5]
        gaps = "; ".join(f"{r['PACKAGE']}.{r['CLASS']} ({r[column]} missed)" for r in worst if int(r[column]))
        counter = "lines" if metric == "LINE" else "branches"
        if gaps:
            blocks.append(Para(f"Classes with the most missed {counter}: {gaps}."))
    return blocks


def build_report(res: Results) -> list:
    catalogue = json.loads((ROOT / "tools" / "report" / "requirements.json").read_text(encoding="utf-8"))
    require(tuple(req["id"] for req in catalogue) == REQUIREMENTS, "Requirement catalogue must list FR-01 through FR-20 in order")
    java = {path.stem: path.read_text(encoding="utf-8") for path in (ROOT / "src" / "main" / "java").rglob("*.java")}
    blocks = _summary(res)
    for number, req in enumerate(catalogue, 1):
        require(all(req[key] for key in ("title", "actor", "description", "preconditions", "rules", "implementation")),
                f"Incomplete catalogue entry for {req['id']}")
        blocks.extend(_requirement(res, number, req, java))
    tables = [block for block in blocks if isinstance(block, Table) and block.caption.startswith("Table ")]
    expected = [(f"Table {n}-{i}: {title}", COLUMNS + (["Pass/Fail"] if i in (3, 4) else []))
                for n in range(1, 21) for i, title in enumerate(TABLE_TITLES, 1)]
    require([(t.caption, t.headers) for t in tables] == expected
            and all(len(row) == len(t.headers) for t in tables for row in t.rows),
            "Final requirement tables do not match the submission layout")
    return blocks
