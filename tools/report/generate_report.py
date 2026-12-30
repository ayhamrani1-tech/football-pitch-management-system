"""Build the final PDF and editable Markdown from one fresh, complete Maven run."""
from __future__ import annotations

import argparse
import io
import json
import shutil
import sys
from pathlib import Path
from tempfile import TemporaryDirectory
from xml.etree.ElementTree import ParseError

import final_content
import render_md
import render_pdf
from results import ROOT
from strict_results import EvidenceError, load_fresh, refresh_snapshot, require

REPORT_NAME = "Football_Pitch_Management_System_Final_Report"


def _publish(submission: Path, pdf: bytes, markdown: str) -> None:
    submission.mkdir(parents=True, exist_ok=True)
    with TemporaryDirectory(prefix=".final-report-", dir=submission) as directory:
        staged = Path(directory)
        new_pdf = staged / f"{REPORT_NAME}.pdf"
        new_md = staged / f"{REPORT_NAME}.md"
        final_pdf, final_md = (submission / path.name for path in (new_pdf, new_md))
        old_pdf = staged / "previous.pdf"
        new_pdf.write_bytes(pdf)
        new_md.write_text(markdown, encoding="utf-8", newline="\n")
        if final_pdf.exists():
            shutil.copy2(final_pdf, old_pdf)
        new_pdf.replace(final_pdf)
        try:
            new_md.replace(final_md)
        except OSError:
            if old_pdf.exists():
                old_pdf.replace(final_pdf)
            else:
                final_pdf.unlink()
            raise
    print(f"Generated {final_pdf}")
    print(f"Generated {final_md}")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--check", action="store_true", help="Validate and render in memory without writing reports or a snapshot")
    mode.add_argument("--refresh-snapshot", action="store_true",
                      help="Also refresh the existing archival results files from this validated run")
    args = parser.parse_args()

    try:
        res, records = load_fresh()
        report = final_content.build_report(res)
        markdown = render_md.render_blocks(report, numbered=False)
        pdf = io.BytesIO()
        render_pdf.render(report, pdf, final_content.TITLE, "Requirements, BDD and Test Evidence",
                          numbered=False, all_landscape=True)
        rendered = pdf.getvalue()
        require(rendered.startswith(b"%PDF-") and rendered.rstrip().endswith(b"%%EOF"), "ReportLab produced an invalid PDF")
        require(markdown.count("\n```gherkin\n") == 20, "Markdown does not contain all 20 real Gherkin sources")
    except (EvidenceError, KeyError, TypeError, json.JSONDecodeError, ParseError, OSError) as exc:
        print(f"[ERROR] {exc}", file=sys.stderr)
        print(r"Run scripts\generate-coverage.bat and keep the artifacts from that one run.", file=sys.stderr)
        return 1

    totals = res.suite_totals()
    print(f"Validated {len(records)} evidence records and {totals['tests']} Surefire executions "
          f"from {res.run_info['executed']}.")
    if args.check:
        print("PDF and Markdown rendered successfully in memory; no report or snapshot files written.")
        return 0

    try:
        _publish(ROOT / "docs" / "submission", rendered, markdown)
        if args.refresh_snapshot:
            refresh_snapshot(res, records)
            print("Refreshed the existing results snapshot.")
    except (EvidenceError, OSError) as exc:
        print(f"[ERROR] Cannot write the final report or requested snapshot: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
