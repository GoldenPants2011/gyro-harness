"""验证：纯陀螺搬运 vs 加速度计修正倾角后的搬运误差（不需要罗盘）。

对每个 bench 包：
- u0 = 按下前后 0.5 s 加速度计均值（设备系"上"）
- 纯陀螺：u(t) 按 exp(ωdt)ᵀ 递推
- 融合：同一递推 + 在"准静止"时刻朝加速度计方向做一阶修正（α=0.02）
- 结算时刻用加速度计均值当真值，比较两者与真值的夹角

用法：python tools/verify_tilt_fusion.py
"""
import glob
import json
import math
import os

import numpy as np

BASE = r"field-inbox"
G0 = 9.80665


def load(d):
    g, a = [], []
    for line in open(os.path.join(d, "raw.csv")):
        if line.startswith("#") or line.startswith("t_ns"):
            continue
        p = line.strip().split(",")
        if len(p) < 5:
            continue
        rec = (int(p[0]), np.array([float(p[2]), float(p[3]), float(p[4])]))
        (g if p[1] == "g" else a).append(rec)
    return g, a


def expso3(w, dt):
    v = np.asarray(w, float) * dt
    th = np.linalg.norm(v)
    if th < 1e-12:
        return np.eye(3)
    k = v / th
    K = np.array([[0, -k[2], k[1]], [k[2], 0, -k[0]], [-k[1], k[0], 0]])
    return np.eye(3) + math.sin(th) * K + (1 - math.cos(th)) * (K @ K)


def ang(u, v):
    u = u / np.linalg.norm(u)
    v = v / np.linalg.norm(v)
    return math.degrees(math.acos(max(-1, min(1, float(u @ v)))))


def main():
    print(f"{'run':19s} {'时长s':>6s} {'转角':>6s} {'纯陀螺倾角差':>12s} {'融合后倾角差':>12s}")
    for d in sorted(glob.glob(os.path.join(BASE, "run-*"))):
        g, a = load(d)
        if len(g) < 2000 or len(a) < 2000:
            continue
        meta = json.load(open(os.path.join(d, "meta.json"), encoding="utf-8"))
        press = meta["press_ns"]
        dur = (g[-1][0] - press) / 1e9

        near = [v for t, v in a if press - 0.5e9 <= t <= press]
        if not near:
            continue
        u0 = np.mean(near, axis=0)
        u0 /= np.linalg.norm(u0)

        # 加速度计按时间索引（两者同率，但用最近值更稳）
        at = np.array([t for t, _ in a])
        av = np.array([v for _, v in a])

        def accel_at(t):
            i = int(np.searchsorted(at, t))
            i = min(max(i, 0), len(at) - 1)
            return av[i]

        up_g = u0.copy()   # 纯陀螺
        up_f = u0.copy()   # 融合
        last = None
        alpha = 0.02
        for t, w in g:
            if t <= press:
                last = w
                continue
            if last is None:
                last = w
            wm = 0.5 * (last + w)
            # 上一步到当前步的 dt 用相邻样本差
            dt = 1.0 / 462.0
            Rstep = expso3(wm, dt)
            up_g = Rstep.T @ up_g
            up_f = Rstep.T @ up_f
            me = accel_at(t)
            if abs(np.linalg.norm(me) - G0) < 0.25:  # 准静止才修正
                m = me / np.linalg.norm(me)
                up_f = (1 - alpha) * up_f + alpha * m
                up_f /= np.linalg.norm(up_f)
            last = w

        end = [v for t, v in a if t >= a[-1][0] - 0.5e9]
        ue = np.mean(end, axis=0)
        # 转角：用首末"上"的夹角粗略表示这次搬动的幅度
        rot = ang(u0, ue)
        print(f"{os.path.basename(d)[4:]:19s} {dur:6.1f} {rot:6.1f} {ang(up_g, ue):12.2f} {ang(up_f, ue):12.2f}")


if __name__ == "__main__":
    main()
