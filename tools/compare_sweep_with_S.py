"""对比"无 S"与"有 S（原项目 §97.3 刻度/串扰映射）"两组全量扫场结果。

用法：python tools/compare_sweep_with_S.py
"""
import csv
import os
import statistics as st

BASE = os.path.join(os.path.dirname(__file__), "..", "app", "build")
BASE_SUM = os.path.join(BASE, "all-sessions-blindtime-summary.tsv")
S_SUM = os.path.join(BASE, "all-sessions-blindtime-S-summary.tsv")


def load(path):
    if not os.path.isfile(path):
        return {}
    out = {}
    with open(path, encoding="utf-8") as f:
        for r in csv.DictReader(f, delimiter="\t"):
            out[r["session"]] = r
    return out


def stats(name, rows):
    if not rows:
        print(f"{name}: 无数据")
        return
    dts = [abs(float(r["median_dT_s"])) for r in rows.values()]
    decs = [abs(float(r["median_dec_err_deg"])) for r in rows.values()]
    dts_sorted = sorted(dts)
    n = len(dts_sorted)

    def q(p):
        return dts_sorted[min(n - 1, int(round(p / 100 * (n - 1))))]

    within = sum(1 for x in dts if x <= 60)
    within120 = sum(1 for x in dts if x <= 120)
    print(f"{name}: n={n}")
    print(f"  |dT|  p25 {q(25):7.1f}  p50 {q(50):7.1f}  p75 {q(75):7.1f}  p90 {q(90):7.1f}")
    print(f"  ≤60s: {within:3d}    ≤120s: {within120:3d}")
    print(f"  天顶赤纬误差 |中位| {st.median(decs):6.3f}°  均值 {st.mean(decs):6.3f}°")


def main():
    a = load(BASE_SUM)
    b = load(S_SUM)
    if not b:
        print("S 组还没跑完")
        return
    print("=== 基线（无 S）")
    stats("基线", a)
    print("\n=== 加 S（原项目 §97.3 映射）")
    stats("S", b)

    common = sorted(set(a) & set(b))
    if common:
        da = [abs(float(a[s]["median_dT_s"])) for s in common]
        db = [abs(float(b[s]["median_dT_s"])) for s in common]
        improved = sum(1 for x, y in zip(da, db) if y < x - 1)
        worse = sum(1 for x, y in zip(da, db) if y > x + 1)
        print(f"\n共同会话 {len(common)} 个：变好 {improved}，变差 {worse}，基本不变 {len(common)-improved-worse}")
        print(f"  基线中位 {st.median(da):.1f} s → 加 S 后中位 {st.median(db):.1f} s")
        # 天顶赤纬
        ea = [abs(float(a[s]["median_dec_err_deg"])) for s in common]
        eb = [abs(float(b[s]["median_dec_err_deg"])) for s in common]
        print(f"  天顶赤纬 |中位| {st.median(ea):.3f}° → {st.median(eb):.3f}°")
        print("\n逐会话（按基线误差排序，前 20）：")
        order = sorted(common, key=lambda s: -abs(float(a[s]["median_dT_s"])))
        print(f"{'session':30s} {'基线 dT':>9s} {'加S dT':>9s} {'基线 dec':>9s} {'加S dec':>9s}")
        for s in order[:20]:
            print(f"{s:30s} {float(a[s]['median_dT_s']):+9.1f} {float(b[s]['median_dT_s']):+9.1f} "
                  f"{float(a[s]['median_dec_err_deg']):+9.3f} {float(b[s]['median_dec_err_deg']):+9.3f}")


if __name__ == "__main__":
    main()
