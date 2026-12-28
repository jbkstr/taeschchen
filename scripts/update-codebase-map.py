#!/usr/bin/env python3
"""Generate and verify the auto-generated symbol index inside CODEBASE_MAP.md.

Usage:
  ./scripts/update-codebase-map.py          # Refresh the generated index in CODEBASE_MAP.md
  ./scripts/update-codebase-map.py --check  # Verify CODEBASE_MAP.md is up to date and paths exist
"""

from __future__ import annotations

import argparse
import re
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import List, Optional, Tuple

BEGIN_MARKER = "<!-- BEGIN GENERATED INDEX -->"
END_MARKER = "<!-- END GENERATED INDEX -->"

MAIN_ROOT = Path("app/src/main/java/com/jbkstr/einkaufsliste")
TEST_ROOT = Path("app/src/test/java/com/jbkstr/einkaufsliste")
MAP_FILE = Path("CODEBASE_MAP.md")

# Matches top-level Kotlin declarations (depth 0)
TOP_DECL_RE = re.compile(
    r"^(?:(?:private|internal|public|protected|data|sealed|enum|abstract|open|final|value|inline|suspend|operator|infix|tailrec|external|const)\s+)*"
    r"(class|interface|object|fun|typealias)\s+([A-Za-z_][A-Za-z0-9_]*)\b"
)
TOP_VAL_RE = re.compile(
    r"^(?:(?:internal|public|const)\s+)?val\s+([A-Z][A-Za-z0-9_]*)\b"
)

# Matches member declarations inside a top-level class/interface/object (depth 1)
MEMBER_FUN_RE = re.compile(
    r"^\s+(?:(?:public|internal|protected|suspend|override|open|abstract|inline|operator|infix)\s+)*"
    r"fun\s+([A-Za-z_][A-Za-z0-9_]*)\b"
)
# Matches Room migration vals inside companion object (depth 2)
MIGRATION_VAL_RE = re.compile(r"^\s+val\s+(MIGRATION_\d+_\d+)\b")
TEST_ANNOTATION_RE = re.compile(r"^\s*@Test\b")
COMPOSABLE_ANNOTATION_RE = re.compile(r"^\s*@Composable\b")


@dataclass
class Symbol:
    name: str
    kind: str  # "type", "fun", "composable", "val", "member"
    start_line: int
    end_line: int

    def format(self) -> str:
        loc = f"L{self.start_line}" if self.start_line == self.end_line else f"L{self.start_line}-{self.end_line}"
        prefix = "@Composable " if self.kind == "composable" else ""
        return f"`{prefix}{self.name}` ({loc})"


@dataclass
class FileSummary:
    rel_path: str
    line_count: int
    symbols: List[Symbol]
    member_symbols: List[Symbol]
    test_count: int


def strip_comments_and_strings(line: str, in_block_comment: bool) -> Tuple[str, bool]:
    """Return a version of `line` with comments and string literals replaced by spaces."""
    out: List[str] = []
    i = 0
    n = len(line)
    in_string = False
    while i < n:
        ch = line[i]
        nxt = line[i + 1] if i + 1 < n else ""
        if in_block_comment:
            if ch == "*" and nxt == "/":
                in_block_comment = False
                out.append("  ")
                i += 2
            else:
                out.append(" ")
                i += 1
        elif in_string:
            if ch == "\\" and i + 1 < n:
                out.append("  ")
                i += 2
            elif ch == '"':
                in_string = False
                out.append(" ")
                i += 1
            else:
                out.append(" ")
                i += 1
        else:
            if ch == "/" and nxt == "/":
                break
            if ch == "/" and nxt == "*":
                in_block_comment = True
                out.append("  ")
                i += 2
            elif ch == '"':
                in_string = True
                out.append(" ")
                i += 1
            elif ch == "'" and i + 2 < n and (line[i + 2] == "'" or (line[i + 1] == "\\" and i + 3 < n)):
                step = 4 if line[i + 1] == "\\" else 3
                out.append(" " * step)
                i += step
            else:
                out.append(ch)
                i += 1
    return "".join(out), in_block_comment


def find_block_end(cleaned_lines: List[str], start_idx: int, base_depth: int) -> int:
    """Find the 1-based closing line of a declaration starting at 0-based `start_idx`."""
    depth = base_depth
    opened_brace = False
    paren_depth = 0

    for idx in range(start_idx, len(cleaned_lines)):
        text = cleaned_lines[idx]
        for ch in text:
            if not opened_brace:
                if ch == "(":
                    paren_depth += 1
                elif ch == ")":
                    paren_depth = max(0, paren_depth - 1)
                elif ch == "{" and paren_depth == 0:
                    depth += 1
                    opened_brace = True
            else:
                if ch == "{":
                    depth += 1
                elif ch == "}":
                    depth -= 1
                    if depth == base_depth:
                        return idx + 1

        # Expression-body or abstract declarations without braces end once parens balance
        # and the line doesn't end with an explicit continuation token.
        stripped = text.strip()
        if not opened_brace and paren_depth == 0 and stripped:
            if not stripped.endswith(("=", ",", "(", ":", "->", "&&", "||", "+", "-")):
                # Peek next non-empty line in case `{` or `=` is on the next line
                next_non_empty = ""
                for nxt_idx in range(idx + 1, len(cleaned_lines)):
                    cand = cleaned_lines[nxt_idx].strip()
                    if cand:
                        next_non_empty = cand
                        break
                if not next_non_empty.startswith(("{", "=", ":")):
                    return idx + 1

    return len(cleaned_lines)


def parse_kotlin_file(path: Path, base_root: Path, is_test: bool) -> FileSummary:
    raw_lines = path.read_text(encoding="utf-8").splitlines()
    cleaned_lines: List[str] = []
    in_block = False
    for line in raw_lines:
        cleaned, in_block = strip_comments_and_strings(line, in_block)
        cleaned_lines.append(cleaned)

    symbols: List[Symbol] = []
    members: List[Symbol] = []
    test_count = 0

    depth = 0
    pending_composable = False
    in_top_type = False
    in_companion = False
    companion_depth: Optional[int] = None

    for idx, raw in enumerate(raw_lines):
        cleaned = cleaned_lines[idx]
        stripped = cleaned.strip()

        if TEST_ANNOTATION_RE.match(cleaned):
            test_count += 1

        if COMPOSABLE_ANNOTATION_RE.match(cleaned):
            pending_composable = True
        elif stripped and not stripped.startswith("@"):
            # Consume pending annotation on the first non-annotation line
            was_composable = pending_composable
            pending_composable = False

            if depth == 0:
                m_decl = TOP_DECL_RE.match(cleaned)
                if m_decl:
                    kw, name = m_decl.group(1), m_decl.group(2)
                    end_line = find_block_end(cleaned_lines, idx, base_depth=0)
                    kind = "composable" if (kw == "fun" and was_composable) else ("fun" if kw == "fun" else "type")
                    in_top_type = kind == "type"
                    symbols.append(Symbol(name=name, kind=kind, start_line=idx + 1, end_line=end_line))
                else:
                    in_top_type = False
                    m_val = TOP_VAL_RE.match(cleaned)
                    if m_val:
                        end_line = find_block_end(cleaned_lines, idx, base_depth=0)
                        symbols.append(Symbol(name=m_val.group(1), kind="val", start_line=idx + 1, end_line=end_line))
            elif not is_test and in_top_type and depth == 1:
                if re.match(r"^\s+companion\s+object\b", cleaned):
                    in_companion = True
                    companion_depth = depth
                elif not re.match(r"^\s+private\s+", cleaned):
                    m_fun = MEMBER_FUN_RE.match(cleaned)
                    if m_fun:
                        end_line = find_block_end(cleaned_lines, idx, base_depth=1)
                        members.append(Symbol(name=m_fun.group(1), kind="member", start_line=idx + 1, end_line=end_line))
            elif not is_test and in_top_type and in_companion and depth == 2:
                m_mig = MIGRATION_VAL_RE.match(cleaned)
                if m_mig:
                    end_line = find_block_end(cleaned_lines, idx, base_depth=2)
                    members.append(Symbol(name=m_mig.group(1), kind="val", start_line=idx + 1, end_line=end_line))
                elif not re.match(r"^\s+private\s+", cleaned):
                    m_fun = MEMBER_FUN_RE.match(cleaned)
                    if m_fun:
                        end_line = find_block_end(cleaned_lines, idx, base_depth=2)
                        members.append(Symbol(name=m_fun.group(1), kind="member", start_line=idx + 1, end_line=end_line))

        depth += cleaned.count("{") - cleaned.count("}")
        if depth == 0:
            in_top_type = False
        if in_companion and companion_depth is not None and depth <= companion_depth:
            in_companion = False
            companion_depth = None

    rel_path = path.relative_to(base_root).as_posix()
    return FileSummary(
        rel_path=rel_path,
        line_count=len(raw_lines),
        symbols=symbols,
        member_symbols=members,
        test_count=test_count,
    )


def format_file_bullet(summary: FileSummary, is_test: bool) -> List[str]:
    lines: List[str] = []
    if is_test:
        class_part = ", ".join(s.format() for s in summary.symbols) or "—"
        lines.append(f"- **`{summary.rel_path}`** ({summary.line_count} lines, {summary.test_count} tests): {class_part}")
        return lines

    top_part = ", ".join(s.format() for s in summary.symbols) if summary.symbols else "—"
    lines.append(f"- **`{summary.rel_path}`** ({summary.line_count} lines): {top_part}")
    if summary.member_symbols:
        member_part = ", ".join(s.format() for s in summary.member_symbols)
        lines.append(f"  - Members: {member_part}")
    return lines


def render_generated_block(repo_root: Path) -> str:
    main_dir = repo_root / MAIN_ROOT
    test_dir = repo_root / TEST_ROOT

    main_files = sorted(main_dir.rglob("*.kt"))
    test_files = sorted(test_dir.rglob("*.kt"))

    out: List[str] = [
        BEGIN_MARKER,
        "<!-- Auto-generated by ./scripts/update-codebase-map.py — do not edit manually. -->",
        "",
        f"### Production Code (`{MAIN_ROOT.as_posix()}/`)",
        "",
    ]
    for path in main_files:
        summary = parse_kotlin_file(path, main_dir, is_test=False)
        out.extend(format_file_bullet(summary, is_test=False))

    out.extend([
        "",
        f"### Automated Tests (`{TEST_ROOT.as_posix()}/`)",
        "",
    ])
    for path in test_files:
        summary = parse_kotlin_file(path, test_dir, is_test=True)
        out.extend(format_file_bullet(summary, is_test=True))

    out.append("")
    out.append(END_MARKER)
    return "\n".join(out)


def validate_curated_paths(repo_root: Path, curated_section: str) -> List[str]:
    """Check that every backticked relative file path in the curated section exists."""
    errors: List[str] = []
    candidates = re.findall(r"`([A-Za-z0-9_./-]+\.(?:kt|xml|kts|toml|sh|py|md|yml|ttf))`", curated_section)
    seen = set()
    for rel in candidates:
        if rel in seen or "*" in rel:
            continue
        seen.add(rel)
        # Resolve either from repo root or relative to MAIN_ROOT / TEST_ROOT
        possible_paths = [
            repo_root / rel,
            repo_root / MAIN_ROOT / rel,
            repo_root / TEST_ROOT / rel,
        ]
        if not any(p.exists() for p in possible_paths):
            errors.append(f"Broken path reference in curated CODEBASE_MAP.md: `{rel}`")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate or verify CODEBASE_MAP.md symbol index.")
    parser.add_argument(
        "--check",
        action="store_true",
        help="Verify that CODEBASE_MAP.md is up to date without modifying it.",
    )
    args = parser.parse_args()

    repo_root = Path(__file__).resolve().parent.parent
    map_path = repo_root / MAP_FILE

    if not map_path.exists():
        print(f"ERROR: {MAP_FILE} does not exist.", file=sys.stderr)
        return 1

    original = map_path.read_text(encoding="utf-8")
    start_idx = original.find(BEGIN_MARKER)
    end_idx = original.find(END_MARKER)
    if start_idx == -1 or end_idx == -1 or end_idx < start_idx:
        print(
            f"ERROR: {MAP_FILE} must contain '{BEGIN_MARKER}' and '{END_MARKER}' markers.",
            file=sys.stderr,
        )
        return 1

    curated_prefix = original[:start_idx]
    curated_suffix = original[end_idx + len(END_MARKER):]

    path_errors = validate_curated_paths(repo_root, curated_prefix + curated_suffix)
    if path_errors:
        for err in path_errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1

    generated_block = render_generated_block(repo_root)
    updated = curated_prefix + generated_block + curated_suffix

    if args.check:
        if original != updated:
            print(
                "ERROR: CODEBASE_MAP.md is out of sync with source files. "
                "Run ./scripts/update-codebase-map.py to refresh it.",
                file=sys.stderr,
            )
            return 1
        print("CODEBASE_MAP.md is up to date.")
        return 0

    map_path.write_text(updated, encoding="utf-8")
    print(f"Updated {MAP_FILE}.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
