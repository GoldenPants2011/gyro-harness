#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Pre-push privacy audit for Gyro Harness (public files only; ignores docs/field-inbox/build/.git).

Scans text files under the repo for: precise capture coordinates, site names, personal Windows paths,
device serial/models, SSH keys/tokens/emails/IPs, keystore secrets, tracked docs/field-inbox, etc.
Usage: python tools/privacy_audit.py [--root PATH] [--all]
  --all  also scan local-only dirs (docs/, field-inbox*) for awareness (does NOT mean they are pushed).
Exit code 1 if findings in public scope; 0 if clean.
"""
from __future__ import annotations
import argparse
import collections
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

EXCLUDE_DIRS = {'.git', '.gradle', '.kotlin', 'build', 'docs', 'field-inbox', 'field-inbox-device',
                'field-inbox-ext-20261221', 'field-inbox-new-20261220', 'catalog', 'calibration-pattern',
                '__pycache__'}
BINARY_EXT = {'.zip', '.apk', '.jpg', '.jpeg', '.png', '.pdf', '.bin', '.bsp', '.jar', '.pyc', '.webp', '.aab'}

PATTERNS = {
    'precise_lat_30.8x': r'30\.8[0-2]\d*',
    'precise_lon_120.7x': r'120\.7[0-3]\d*',
    # 真实站点名/样例坐标清单不写进公开脚本（避免审计工具自身泄露线索）；用泛化规则 + 坐标/路径/设备/密钥模式。
    'personal_windows_path': r'C:[\\/]Users[\\/][^\\/\s`"]+',
    'developer_absolute_path': r'(?<![A-Za-z])[D-E]:[\\/](?:Documents[\\/]deepseek-harness|dsh-toolchain)',
    'device_model_brand': r'\b(?:Redmi|Xiaomi|OnePlus|Realme|HUAWEI|OPPO|vivo)\b',
    'token_or_private_key': r'ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|sk-[A-Za-z0-9]{20,}|BEGIN [A-Z ]*PRIVATE KEY|ssh-(rsa|ed25519)\s+AAAA',
    'email': r'[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}',
    'private_ipv4': r'\b(?:10\.\d{1,3}\.\d{1,3}\.\d{1,3}|192\.168\.\d{1,3}\.\d{1,3}|172\.(?:1[6-9]|2\d|3[01])\.\d{1,3}\.\d{1,3})\b',
    'phone_or_mac': r'\b(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}\b|(?<!\d)1[3-9]\d{9}(?!\d)',
    'keystore_password_assignment': r'(?i)(storePassword|keyPassword)\s*=\s*(?!<|\[|\$|"|<random)',
}

# Patterns that are okay in public docs (city-level public info, examples with explicit placeholders).
ALLOW_CONTEXT = [
    r'30\.82\s*[°度]',  # deliberately blurred 0.01°
    r'30\.82\b',
    r'120\.71\b',
    r'31\.2304|121\.4737',  # public city-center synthetic demo coordinates
    r'C:[/\\]Users[/\\]<', r'C:[/\\]Users[/\\]\.\.\.',
    r'<TOKEN>', r'example@', r'noreply@',
]


def is_allowed(text: str, m: re.Match, kind: str = '', rel: str = '') -> bool:
    # allow explicit placeholder/redacted labels near match
    lo, hi = max(0, m.start() - 40), min(len(text), m.end() + 40)
    ctx = text[lo:hi]
    line_start = text.rfind('\n', 0, m.start()) + 1
    line_end = text.find('\n', m.end())
    if line_end < 0:
        line_end = len(text)
    line = text[line_start:line_end]
    if kind in ('precise_lat_30.8x', 'precise_lon_120.7x') and m.group(0) in ('30.8', '120.7'):
        return True  # deliberately blurred to 0.1 deg (~10 km), documented in README/PROGRESS
    if any(w in ctx for w in ('脱敏', '已模糊', '占位', 'placeholder', 'redacted', 'REDACTED', '示例坐标', '禁止', '不写入', '不得', '勿')):
        return True
    if kind == 'phone_or_mac' and any(w in line for w in ('SHA-256', 'SHA256', '证书', 'fingerprint', '指纹', 'APK')):
        return True
    if kind == 'email' and m.group(0) == 'git@github.com':
        return True
    if kind == 'keystore_password_assignment' and (rel.endswith('app/build.gradle.kts') or 'android' in ctx or 'releaseStore' in ctx or 'releaseKey' in ctx):
        return True
    if kind == 'developer_absolute_path' and rel == 'tools/offline/run-offline-eval.ps1' and 'dsh-toolchain' in m.group(0):
        # 本地工具链定位回退（非个人/位置数据；可用 DSH_TOOLCHAINS/JAVA_HOME 覆盖）
        return True
    return False


def scan_file(path: Path):
    try:
        text = path.read_text(encoding='utf-8')
    except (UnicodeDecodeError, OSError):
        return []
    hits = []
    for name, pat in PATTERNS.items():
        for m in re.finditer(pat, text):
            if is_allowed(text, m, name, str(path).replace('\\', '/')):
                continue
            line = text.count('\n', 0, m.start()) + 1
            snippet = text.splitlines()[line - 1].strip()
            hits.append((name, line, m.group(0), snippet[:200]))
    return hits


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--root', default=str(Path(__file__).resolve().parent.parent))
    ap.add_argument('--all', action='store_true', help='also scan local-only dirs (docs/field-inbox)')
    args = ap.parse_args()
    root = Path(args.root)
    findings = collections.defaultdict(list)
    scanned = 0
    for dp, ds, fs in os.walk(root):
        rel_dir = Path(dp).relative_to(root)
        if not args.all:
            ds[:] = [d for d in ds if d not in EXCLUDE_DIRS]
        else:
            ds[:] = [d for d in ds if d not in {'.git', '.gradle', '.kotlin', 'build', '__pycache__'}]
        for f in fs:
            p = Path(dp) / f
            if f == 'privacy_audit.py':
                continue
            if p.suffix.lower() in BINARY_EXT:
                continue
            scanned += 1
            for h in scan_file(p):
                findings[h[0]].append((str(p.relative_to(root)).replace('\\', '/'),) + h[1:])
    total = sum(len(v) for v in findings.values())
    print(f'scanned files={scanned}; findings={total}')
    for name, rows in sorted(findings.items()):
        print(f'\n=== {name}: {len(rows)} ===')
        for r in rows[:80]:
            print(f'  {r[0]}:{r[1]}: [{r[2]}] {r[3]}')
        if len(rows) > 80:
            print(f'  ... {len(rows)-80} more')
    # git-specific checks when .git exists
    git = root / '.git'
    if git.exists():
        try:
            def gitout(*a):
                git_exe = shutil.which('git') or r'E:\dsh-toolchain\flutter\bin\mingit\cmd\git.exe'
                return subprocess.check_output([git_exe, '-C', str(root), *a], text=True, encoding='utf-8', errors='replace').splitlines()
            tracked_sensitive = [x for x in gitout('ls-files') if x.startswith(('docs/', 'field-inbox')) or '/field-inbox' in x or x.endswith(('.jks', '.keystore')) or x == 'keystore.properties']
            print('\n=== git tracked sensitive paths ===')
            print(f'tracked docs/field-inbox/keystore: {len(tracked_sensitive)}')
            for x in tracked_sensitive[:40]:
                print('  ', x)
            remotes = gitout('remote', '-v')
            print('\n=== git remotes ===')
            for r in remotes:
                print('  ', r)
        except Exception as e:
            print('git check skipped:', e)
    return 1 if total else 0


if __name__ == '__main__':
    sys.exit(main())
