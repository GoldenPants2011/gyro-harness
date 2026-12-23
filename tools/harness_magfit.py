"""从台架数据里拟合磁力计的硬铁偏置，并检验"修正后 ΔA 是否塌回 0"。

思路：手机绕多个姿态转动时，磁矢量在**机体坐标系**里描出一个球面，
球心就是硬铁偏置 b（软铁会把它拉成椭球，先按球处理）。球心一旦扣掉，
同一地点的航向就不再随姿态漂。

用法：python tools/harness_magfit.py <field-inbox 目录> [run 前缀...]
"""
import glob
import json
import math
import os
import sys

import numpy as np

BASE = sys.argv[1] if len(sys.argv) > 1 else \
    r"field-inbox"
ONLY = sys.argv[2:] if len(sys.argv) > 2 else None


def load_raw(path):
    g, a, m = [], [], []
    with open(path) as f:
        for line in f:
            if line.startswith("#") or line.startswith("t_ns"):
                continue
            p = line.strip().split(",")
            if len(p) < 5:
                continue
            rec = (int(p[0]), np.array([float(p[2]), float(p[3]), float(p[4])]))
            (g if p[1] == "g" else a if p[1] == "a" else m).append(rec)
    return g, a, m


def runs():
    for d in sorted(glob.glob(os.path.join(BASE, "run-*"))):
        name = os.path.basename(d)
        if ONLY and not any(name.startswith("run-" + p) or name.endswith(p) for p in ONLY):
            continue
        yield name, d


def attitude(a, m):
    a = np.asarray(a, float)
    an = np.linalg.norm(a)
    if an < 0.1:
        return None
    a = a / an
    H = np.cross(m, a)
    hn = np.linalg.norm(H)
    if hn < 1e-6:
        return None
    H = H / hn
    return np.vstack([H, np.cross(a, H), a])


def expso3(w, dt):
    v = np.asarray(w, float) * dt
    th = np.linalg.norm(v)
    if th < 1e-9:
        return np.eye(3) + np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
    k = v / th
    K = np.array([[0, -k[2], k[1]], [k[2], 0, -k[0]], [-k[1], k[0], 0]])
    return np.eye(3) + math.sin(th) * K + (1 - math.cos(th)) * (K @ K)


def az(R):
    return math.degrees(math.atan2(R[0, 1], R[1, 1])) % 360.0


def wrap(d):
    return (d + 540.0) % 360.0 - 180.0


def fit_sphere(M):
    """解 |m|^2 = 2 m·b + (R^2 - |b|^2) 的最小二乘。"""
    A = np.hstack([2 * M, np.ones((len(M), 1))])
    y = (M ** 2).sum(axis=1)
    sol, *_ = np.linalg.lstsq(A, y, rcond=None)
    b = sol[:3]
    k = sol[3]
    R2 = k + float(b @ b)
    R = math.sqrt(R2) if R2 > 0 else float("nan")
    return b, R


def main():
    pool = []
    per_run = {}
    for name, d in runs():
        meta = json.load(open(os.path.join(d, "meta.json"), encoding="utf-8"))
        g, a, m = load_raw(os.path.join(d, "raw.csv"))
        mags = np.array([v for _, v in m])
        good = mags[(np.linalg.norm(mags, axis=1) < 120)]  # 排除贴磁铁的包
        per_run[name] = (meta, g, a, m, good)
        pool.append(good)
    M = np.vstack(pool)
    b, R = fit_sphere(M)
    resid = np.linalg.norm(M - b, axis=1)
    print(f"样本 {len(M)}  硬铁偏置 b = ({b[0]:+.2f}, {b[1]:+.2f}, {b[2]:+.2f}) µT  |b| = {np.linalg.norm(b):.2f}")
    print(f"拟合半径 R = {R:.2f} µT；扣掉 b 之后 |m-b| 的均值/标准差 = {resid.mean():.2f} / {resid.std():.2f} µT")
    print(f"原始 |m| 的均值/标准差 = {np.linalg.norm(M, axis=1).mean():.2f} / {np.linalg.norm(M, axis=1).std():.2f} µT\n")

    print(f"{'run':19s} {'dlt原':>8s} {'dlt修正':>8s} {'|B|均':>7s} {'|B-b|均':>8s} {'posture':>8s}")
    for name, (meta, g, a, m, good) in per_run.items():
        press = meta["press_ns"]
        ref_a = meta["reference"]["accel"]
        ref_m = np.asarray(meta["reference"]["mag"], float)
        # 陀螺积分
        D = np.eye(3)
        anchor, lastw = press, None
        for t, v in g:
            if t <= press:
                lastw = np.asarray(v, float)
                continue
            dt = (t - anchor) / 1e9
            if dt <= 0:
                continue
            w = np.asarray(v, float)
            wp = lastw if lastw is not None else w
            D = D @ expso3(0.5 * (wp + w), dt)
            anchor, lastw = t, w
        a_end = np.asarray(a[-1][1], float)
        m_end = np.asarray(m[-1][1], float)
        ref_m_c = ref_m - b
        m_end_c = m_end - b
        R0 = attitude(ref_a, ref_m)
        R0c = attitude(ref_a, ref_m_c)
        Re = attitude(a_end, m_end)
        Rec = attitude(a_end, m_end_c)
        if None in (R0, R0c, Re, Rec):
            continue
        d_raw = wrap(az(R0 @ D) - az(Re))
        d_cor = wrap(az(R0c @ D) - az(Rec))
        up_p = np.asarray(ref_a, float); up_p = up_p / np.linalg.norm(up_p)
        up_e = a_end / np.linalg.norm(a_end)
        posture = math.degrees(math.acos(max(-1, min(1, float(up_p @ up_e)))))
        print(f"{name[4:]:19s} {d_raw:8.2f} {d_cor:8.2f} "
              f"{np.linalg.norm(good, axis=1).mean():7.1f} {np.linalg.norm(good - b, axis=1).mean():8.1f} {posture:8.1f}")


if __name__ == "__main__":
    main()
