#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Generate exhaustive Kotlin declaration index + symbol glossary for Gyro Harness.

Outputs (repo root, public — docs/ is excluded from git):
  FUNCTION_INDEX.md    all fun/class/object/interface declarations with file/line/kind/declaration
  GLOSSARY_SYMBOLS.md  every declaration with its KDoc/leading-comment summary (auto glossary)
"""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parent.parent
MAIN = ROOT / "app/src/main/kotlin/com/dsh/gyroharness"
TEST = ROOT / "app/src/test/kotlin/com/dsh/gyroharness"
OUT_INDEX = ROOT / "FUNCTION_INDEX.md"
OUT_SYMBOLS = ROOT / "GLOSSARY_SYMBOLS.md"

PAT = re.compile(
    r'^\s*(?:(?:public|internal|private|protected|suspend|inline|operator|infix|tailrec|abstract|open|override|data|sealed|enum|annotation|value|inner|companion|lateinit|external|actual|expect|const)\s+)*'
    r'(fun|class|object|interface)\s+([A-Za-z_][A-Za-z0-9_]*)'
)
PACKAGE_RE = re.compile(r'^\s*package\s+([\w.]+)')


def summary_before(lines, idx):
    """Return short KDoc/leading // summary immediately before declaration line index idx."""
    j = idx - 1
    # skip pure annotations/blank lines between KDoc and declaration
    while j >= 0 and lines[j].strip() == "":
        j -= 1
    if j >= 0 and lines[j].strip().endswith("*/"):
        k = j
        while k >= 0 and "/**" not in lines[k]:
            k -= 1
        if k >= 0:
            parts = []
            for t in lines[k:j + 1]:
                s = t.strip().strip("/*").strip()
                s = s.replace("*/", "").strip()
                if not s or s.startswith("@"):
                    continue
                parts.append(s)
            if parts:
                txt = " ".join(parts)
                txt = re.sub(r"\s+", " ", txt).strip()
                return txt[:220]
    # fallback: contiguous // comments immediately above (after annotations skipped)
    j = idx - 1
    while j >= 0 and (lines[j].strip().startswith("@") or lines[j].strip() == ""):
        j -= 1
    acc = []
    while j >= 0 and lines[j].strip().startswith("//"):
        s = lines[j].strip()[2:].strip()
        if s and not s.startswith("SPDX"):
            acc.append(s)
        j -= 1
    if acc:
        return " ".join(reversed(acc))[:220]
    return ""


def scan(base, modules=None):
    """yield (module, relpath, file, line_no, kind, name, decl, summary)"""
    if not base.is_dir():
        return
    files = sorted(base.rglob("*.kt"))
    for p in files:
        rel = p.relative_to(base)
        module = rel.parts[0] if len(rel.parts) > 1 else "root"
        if modules is not None and module not in modules:
            continue
        try:
            lines = p.read_text(encoding="utf-8").splitlines()
        except UnicodeDecodeError:
            continue
        for i, l in enumerate(lines):
            m = PAT.match(l)
            if not m:
                continue
            kind, name = m.group(1), m.group(2)
            decl = re.sub(r"\s+", " ", l.strip())
            yield (module, str(rel).replace("\\", "/"), p.name, i + 1, kind, name, decl, summary_before(lines, i))


def esc(s):
    return s.replace("|", "\\|").replace("\n", " ")


def main():
    modules_main = ["astro", "field", "core", "android", "ui", "harness"]
    main_hits = list(scan(MAIN, set(modules_main)))
    test_hits = list(scan(TEST))

    out = []
    out += ["# 全量函数 / 类型索引（自动生成）", ""]
    out += ["> 由 `tools/build_function_index.py` 从 `app/src/main/kotlin/com/dsh/gyroharness`（含 `harness`）自动提取；", "> 覆盖所有匹配的 `fun` / `class` / `object` / `interface` 声明（含 private 辅助函数、data class、companion 内成员、局部声明若匹配）。", "> 测试与离线工具附录覆盖 `app/src/test/kotlin/com/dsh/gyroharness`。符号摘要词汇表见 [GLOSSARY_SYMBOLS.md](GLOSSARY_SYMBOLS.md)，术语/缩写/核心函数见 [GLOSSARY.md](GLOSSARY.md)。", ""]
    out += ["## 主工程（app/src/main/kotlin）", ""]
    total_main_fun = total_main_type = 0
    for module in modules_main:
        mod_hits = [h for h in main_hits if h[0] == module]
        out += [f"## {module}", ""]
        for rel in sorted({h[1] for h in mod_hits}, key=lambda s: s.lower()):
            hits = [h for h in mod_hits if h[1] == rel]
            out += [f"### `{rel}`", "", "| 行 | 类型 | 名称 | 声明 |", "|---:|---|---|---|"]
            for (_, _, fname, ln, kind, name, decl, _s) in hits:
                if kind == "fun":
                    total_main_fun += 1
                else:
                    total_main_type += 1
                out.append(f"| {ln} | {kind} | `{name}` | `{esc(decl)[:260]}` |")
            out.append("")
    out += [f"主工程合计：**{len(main_hits)}** 个声明（fun {total_main_fun} / 类型 {total_main_type}）。", ""]

    out += ["## 测试与离线工具附录（app/src/test/kotlin）", ""]
    tfun = ttype = 0
    for rel in sorted({h[1] for h in test_hits}, key=lambda s: s.lower()):
        hits = [h for h in test_hits if h[1] == rel]
        out += [f"### `{rel}`", "", "| 行 | 类型 | 名称 | 声明 |", "|---:|---|---|---|"]
        for (_, _, fname, ln, kind, name, decl, _s) in hits:
            if kind == "fun":
                tfun += 1
            else:
                ttype += 1
            out.append(f"| {ln} | {kind} | `{name}` | `{esc(decl)[:260]}` |")
        out.append("")
    out += [f"测试/离线工具附录合计：**{len(test_hits)}** 个声明（fun {tfun} / 类型 {ttype}）。", f"全库合计：**{len(main_hits) + len(test_hits)}** 个声明。", ""]
    OUT_INDEX.write_text("\n".join(out), encoding="utf-8")

    # Auto glossary of symbols with KDoc summaries
    g = ["# 全量函数 / 类型符号词汇表（自动生成）", "",
         "> 由 `tools/build_function_index.py` 从主工程与测试源码的 KDoc/紧邻 `//` 注释自动摘要；未写注释的声明摘要为空（按文件/行/签名查阅 [FUNCTION_INDEX.md](FUNCTION_INDEX.md)）。",
         "> 人工整理的专业术语、缩写与核心函数说明见 [GLOSSARY.md](GLOSSARY.md)。", ""]
    for title, hits, mods in (("主工程", main_hits, modules_main), ("测试 / 离线工具", test_hits, None)):
        g += [f"## {title}", ""]
        files = sorted({h[1] for h in hits}, key=lambda s: s.lower())
        for rel in files:
            hs = [h for h in hits if h[1] == rel]
            g += [f"### `{rel}`", "", "| 行 | 类型 | 符号 | 摘要 |", "|---:|---|---|---|"]
            for (_, _, fname, ln, kind, name, decl, s) in hs:
                g.append(f"| {ln} | {kind} | `{name}` | {esc(s) if s else '—'} |")
            g.append("")
    OUT_SYMBOLS.write_text("\n".join(g), encoding="utf-8")
    print("wrote", OUT_INDEX, "main", len(main_hits), "test", len(test_hits))
    print("wrote", OUT_SYMBOLS, "summaries", sum(1 for h in main_hits if h[7]), "/", len(main_hits), "main;", sum(1 for h in test_hits if h[7]), "/", len(test_hits), "test")


if __name__ == "__main__":
    main()
