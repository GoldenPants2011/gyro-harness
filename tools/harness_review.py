"""陀螺台架离线复核：把 harness/<run> 的原始样本重算一遍。

回答三个问题：
1) 陀螺积分出的 3D 转角，与"加速度计+磁力计"独立算出的转角差多少？（只看模长，不受磁航向污染）
2) 结束姿态里，陀螺给出的"上"与加速度计的"上"差多少？（纯陀螺 vs 纯重力，磁力计完全不参与）
3) ΔA 是不是姿态变化造成的？（对比 |B| 随姿态的变化、以及姿态跨越角的符号）

用法：python tools/harness_review.py [field-inbox 目录]
"""
import json, os, glob, math, sys
import numpy as np

BASE = sys.argv[1] if len(sys.argv) > 1 else \
    r"..\star-positioning\field-inbox"


def attitude(a, m):
    """等价 SensorManager.getRotationMatrix：行 = 东/北/上（设备系坐标）。"""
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


def rot_angle(R):
    return math.degrees(math.acos(max(-1.0, min(1.0, (np.trace(R) - 1) / 2))))


def az(R):
    return math.degrees(math.atan2(R[0, 1], R[1, 1])) % 360.0


def wrap(d):
    return (d + 540.0) % 360.0 - 180.0


def vec_angle(u, v):
    u = np.asarray(u, float); v = np.asarray(v, float)
    return math.degrees(math.acos(max(-1.0, min(1.0, float(u @ v) / (np.linalg.norm(u) * np.linalg.norm(v))))))


def load_raw(path):
    g, a, m = [], [], []
    with open(path) as f:
        for line in f:
            if line.startswith("#") or line.startswith("t_ns"):
                continue
            p = line.strip().split(",")
            if len(p) < 5:
                continue
            rec = (int(p[0]), [float(p[2]), float(p[3]), float(p[4])])
            (g if p[1] == "g" else a if p[1] == "a" else m).append(rec)
    return g, a, m


def main():
    print(f"{'run':19s} {'dlt':>7s} {'rot_t':>6s} {'rot_g':>6s} {'ratio':>6s} "
          f"{'tiltErr':>7s} {'posture':>7s} {'|B|p':>6s} {'|B|e':>6s} {'dB':>6s}")
    for d in sorted(glob.glob(os.path.join(BASE, "run-*"))):
        meta = json.load(open(os.path.join(d, "meta.json"), encoding="utf-8"))
        press = meta["press_ns"]
        ref_a, ref_m = meta["reference"]["accel"], meta["reference"]["mag"]
        R0 = attitude(ref_a, ref_m)
        g, a, m = load_raw(os.path.join(d, "raw.csv"))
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
        Rend = attitude(a[-1][1], m[-1][1])
        Rg = R0 @ D
        tilt_err = vec_angle(Rg[2], a[-1][1])          # 纯陀螺 vs 纯重力
        posture = vec_angle(ref_a, a[-1][1])           # 姿态跨越角
        bp = float(np.linalg.norm(ref_m))
        be = float(np.linalg.norm(m[-1][1]))
        print(f"{os.path.basename(d)[4:]:19s} {wrap(az(Rg)-az(Rend)):7.2f} "
              f"{rot_angle(R0.T @ Rend):6.1f} {rot_angle(D):6.1f} "
              f"{rot_angle(D)/max(rot_angle(R0.T @ Rend),1e-6):6.3f} "
              f"{tilt_err:7.2f} {posture:7.1f} {bp:6.1f} {be:6.1f} {be-bp:6.1f}")


if __name__ == "__main__":
    main()
