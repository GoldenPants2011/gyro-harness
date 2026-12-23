"""分析全量盲对时扫描结果。

输入：
  app/build/all-sessions-blindtime.tsv          逐帧
  app/build/all-sessions-blindtime-summary.tsv  逐会话

输出：
  - 总体分布（会话中位 |dT| 的分位数）
  - 会话内一致性（同一会话各帧的离散度）
  - 与钟状态的相关性（uncertainty_ms / stale / 同步老化）
  - 天顶赤纬误差分布（与纬度的差，用来判断姿态/标定残差）
"""
import csv
import os
import statistics as st

BASE = os.path.join(os.path.dirname(__file__), "..", "app", "build")
FRAME = os.path.join(BASE, "all-sessions-blindtime.tsv")
SUM = os.path.join(BASE, "all-sessions-blindtime-summary.tsv")


def load(path):
    if not os.path.isfile(path):
        return []
    with open(path, encoding="utf-8") as f:
        return list(csv.DictReader(f, delimiter="\t"))


def quantiles(xs, qs=(0, 10, 25, 50, 75, 90, 100)):
    if not xs:
        return {}
    s = sorted(xs)
    out = {}
    for q in qs:
        i = min(len(s) - 1, max(0, int(round(q / 100 * (len(s) - 1)))))
        out[q] = s[i]
    return out


def main():
    frames = load(FRAME)
    sums = load(SUM)
    if not frames:
        print("还没有结果文件（扫描可能仍在运行）")
        return

    print(f"会话 {len(sums)} 个，可用帧 {len(frames)} 帧\n")

    # ---- 逐会话中位偏差
    med = [float(r["median_dT_s"]) for r in sums]
    amed = [abs(x) for x in med]
    q = quantiles(amed)
    print("会话中位 |盲对时偏差| 分位数（秒）：")
    for k in (0, 10, 25, 50, 75, 90, 100):
        print(f"  p{k:<3} {q[k]:9.1f}")

    within = {60: 0, 120: 0, 300: 0, 3600: 0}
    for x in amed:
        for lim in within:
            if x <= lim:
                within[lim] += 1
    print("\n落在阈值内的会话：")
    for lim in sorted(within):
        print(f"  |dT| ≤ {lim:5d} s : {within[lim]:3d} / {len(amed)}")

    # ---- 会话内一致性
    by_sess = {}
    for r in frames:
        by_sess.setdefault(r["session"], []).append(float(r["dT_s"]))
    spreads = [max(v) - min(v) for v in by_sess.values() if len(v) >= 3]
    if spreads:
        print(f"\n会话内离散度（帧间极差）中位 {st.median(spreads):.1f} s，"
              f"p90 {sorted(spreads)[int(0.9*(len(spreads)-1))]:.1f} s")

    # ---- 与钟状态的相关性
    print("\n钟状态 vs 偏差：")
    groups = {"stale=1": [], "stale=0": [], "unc<200ms": [], "unc>=200ms": [],
              "age<10min": [], "age>=10min": []}
    for r in sums:
        x = abs(float(r["median_dT_s"]))
        unc = float(r["clock_unc_ms"])
        age = float(r["last_sync_age_min"])
        stale = r["stale"] == "1"
        groups["stale=1" if stale else "stale=0"].append(x)
        if unc >= 0:
            groups["unc<200ms" if unc < 200 else "unc>=200ms"].append(x)
        if age >= 0:
            groups["age<10min" if age < 10 else "age>=10min"].append(x)
    for k, v in groups.items():
        if v:
            print(f"  {k:<12} n={len(v):3d}  中位 |dT| {st.median(v):8.1f} s")

    # ---- 天顶赤纬误差（与纬度差）
    dec = [float(r["median_dec_err_deg"]) for r in sums]
    if dec:
        print("\n天顶赤纬−纬度（度）：")
        dq = quantiles(dec)
        for k in (0, 10, 50, 90, 100):
            print(f"  p{k:<3} {dq[k]:+7.3f}")

    # ---- 最差/最好
    sums_sorted = sorted(sums, key=lambda r: abs(float(r["median_dT_s"])))
    print("\n最好的 5 个会话：")
    for r in sums_sorted[:5]:
        print(f"  {r['session']:<28} dT {float(r['median_dT_s']):+8.1f} s  "
              f"dec {float(r['median_dec_err_deg']):+.3f}°  unc {float(r['clock_unc_ms']):.0f} ms  "
              f"age {float(r['last_sync_age_min']):.1f} min")
    print("\n最差的 5 个会话：")
    for r in sums_sorted[-5:]:
        print(f"  {r['session']:<28} dT {float(r['median_dT_s']):+8.1f} s  "
              f"dec {float(r['median_dec_err_deg']):+.3f}°  unc {float(r['clock_unc_ms']):.0f} ms  "
              f"age {float(r['last_sync_age_min']):.1f} min")


if __name__ == "__main__":
    main()
