"""对一段"静置"陀螺数据做 Allan 方差分析，给出偏置稳定性与寻北可用精度。

用法：python tools/harness_allan.py <run 目录或 field-inbox>
"""
import glob
import json
import math
import os
import sys

import numpy as np

RATE_EARTH = 15.041  # deg/h


def load_gyro(run_dir):
    t, v = [], []
    for line in open(os.path.join(run_dir, "raw.csv")):
        if line.startswith("#") or line.startswith("t_ns"):
            continue
        p = line.strip().split(",")
        if len(p) < 5 or p[1] != "g":
            continue
        t.append(int(p[0]))
        v.append([float(p[2]), float(p[3]), float(p[4])])
    return np.array(t), np.array(v)


def allan_dev(x, dt, taus):
    """重叠 Allan 偏差（deg/h），x: deg/s，dt: 采样间隔 s。"""
    out = []
    for tau in taus:
        m = max(1, int(round(tau / dt)))
        if m * 2 > len(x):
            break
        c = np.cumsum(np.insert(x, 0, 0.0))
        y = (c[m:] - c[:-m]) / m          # 长度 N-m+1 的块均值
        d = np.diff(y)
        avar = np.sum(d * d) / (2.0 * len(d))
        out.append((m * dt, math.sqrt(avar) * 3600.0))
    return out


def main():
    path = sys.argv[1] if len(sys.argv) > 1 else \
        r"field-inbox"
    runs = [path] if os.path.exists(os.path.join(path, "raw.csv")) else sorted(glob.glob(os.path.join(path, "run-*")))
    for d in runs[-1:]:
        t, v = load_gyro(d)
        if len(v) < 1000:
            continue
        span = (t[-1] - t[0]) / 1e9
        dt = span / (len(v) - 1)
        meta = json.load(open(os.path.join(d, "meta.json"), encoding="utf-8"))
        print(f"{os.path.basename(d)}: {len(v)} 样本 / {span:.1f} s ({len(v)/span:.0f} Hz)  "
              f"记录时长 {meta['result']['elapsed_ms']/1000:.1f} s")
        mean = v.mean(axis=0) * 3600.0
        print(f"均值偏置 (deg/h) = ({mean[0]:+.1f}, {mean[1]:+.1f}, {mean[2]:+.1f})   |b| = {np.linalg.norm(mean):.1f}")

        # 温度/预热引起的线性漂移：前后各 60 s 的均值差
        n = len(v)
        head = v[: int(60 / dt)].mean(axis=0) * 3600
        tail = v[-int(60 / dt):].mean(axis=0) * 3600
        print(f"前 60 s 均值 vs 后 60 s 均值 (deg/h)：({tail[0]-head[0]:+.1f}, {tail[1]-head[1]:+.1f}, {tail[2]-head[2]:+.1f})")

        taus = [1, 2, 5, 10, 20, 30, 60, 120, 240, 480]
        print(f"\n{'tau(s)':>7s} " + " ".join(f"{a:>8s}" for a in ("x", "y", "z")) + "   |σ|")
        res = {}
        for i in range(3):
            res[i] = allan_dev(v[:, i], dt, taus)
        for k, (tau, _) in enumerate(res[0]):
            vals = [res[i][k][1] for i in range(3)]
            mag = math.sqrt(sum(a * a for a in vals))
            print(f"{tau:7.1f} " + " ".join(f"{a:8.2f}" for a in vals) + f" {mag:8.2f}")

        # 寻北可用精度：两位置法，残余=两位置之间的偏置漂移(~ADEV at 60-120s)
        def adev_at(tau):
            for i in range(3):
                for t_, a_ in res[i]:
                    if abs(t_ - tau) < 1e-6:
                        return math.sqrt(sum(res[j][k][1] ** 2 for j in range(3)))
            return float("nan")

        omega_h = RATE_EARTH * math.cos(math.radians(31.0))
        print(f"\n31°N 水平分量 Ωh = {omega_h:.2f} deg/h")
        for tau in (30, 60, 120):
            s = adev_at(tau)
            if not math.isnan(s):
                print(f"  两位置间隔 ~{tau}s：残余 {s:.2f} deg/h → 方位误差 {math.degrees(math.atan(s/omega_h)):.1f}°")


if __name__ == "__main__":
    main()
