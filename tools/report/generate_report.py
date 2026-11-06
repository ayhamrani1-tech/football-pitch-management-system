"""Generates the submission report (PDF, DOCX, Markdown) and the generated documentation from real test results.

Usage:  python tools/report/generate_report.py [--skip-pdf] [--skip-docx]
Run the tests first (scripts\\generate-coverage.bat) so that target/ contains fresh results.
"""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import content  # noqa: E402
import render_md  # noqa: E402
from results import ROOT, load  # noqa: E402

REPORT_NAME = "Football_Pitch_Management_System_Testing_Report"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--skip-pdf", action="store_true")
    parser.add_argument("--skip-docx", action="store_true")
    args = parser.parse_args()

    res = load()
    print(f"Results source : {res.source}")
    print(f"Test run       : {res.run_info.get('executed', 'Not Run')}")
    cfg = content.load_config()
    header = f"{cfg['title']} \u2014 Testing Report"
    footer = cfg["course"] if not cfg["course"].startswith("[") else "Software Engineering Project"

    docs = ROOT / "docs"
    submission = docs / "submission"
    submission.mkdir(parents=True, exist_ok=True)

    report = content.build_report(res)
    render_md.render(report, submission / f"{REPORT_NAME}.md")
    print(f"Markdown       : {submission / (REPORT_NAME + '.md')}")

    render_md.render(content.doc_requirements(), docs / "REQUIREMENTS.md", numbered=False)
    render_md.render(content.doc_bdd(res), docs / "BDD_SCENARIOS.md", numbered=False)
    render_md.render(content.doc_cases(res, ("EP", "BVA"), "Black-Box Test Cases (EP and 2-BVA)"),
                     docs / "BLACK_BOX_TEST_CASES.md", numbered=False)
    render_md.render(content.doc_cases(res, ("STATEMENT", "BRANCH"), "White-Box Test Cases (Statement and Branch Coverage)"),
                     docs / "WHITE_BOX_TEST_CASES.md", numbered=False)
    render_md.render(content.doc_results(res), docs / "TEST_EXECUTION_RESULTS.md", numbered=False)
    render_md.render(content.doc_coverage(res), docs / "COVERAGE_REPORT.md", numbered=False)
    print("Generated docs : REQUIREMENTS, BDD_SCENARIOS, BLACK_BOX_TEST_CASES, WHITE_BOX_TEST_CASES, TEST_EXECUTION_RESULTS, COVERAGE_REPORT")

    if not args.skip_docx:
        import render_docx
        render_docx.render(report, submission / f"{REPORT_NAME}.docx", header, footer)
        print(f"DOCX           : {submission / (REPORT_NAME + '.docx')}")
    if not args.skip_pdf:
        import render_pdf
        render_pdf.render(report, submission / f"{REPORT_NAME}.pdf", header, footer)
        print(f"PDF            : {submission / (REPORT_NAME + '.pdf')}")

    total = res.count()
    print(f"Test cases     : {total} recorded ({res.count(outcome='Pass')} pass, {res.count(outcome='Fail')} fail, "
          f"{res.count(outcome='Not Run')} not run)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
