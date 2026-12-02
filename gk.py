import math, os, sys, time, itertools
import numpy as np
from PIL import Image

SS = int(os.environ.get("SS", 4))
CELL = 256
COLS, ROWS = 6, 4
W = CELL * SS
CAM = 7.0
TH = math.radians(106)


def smooth(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def smin(a, b, k):
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
    return b * (1 - h) + a * h - k * h * (1 - h)


def table(k, n=24):
    return np.random.RandomState(100 + k).rand(n).astype(np.float32) - 0.5


# ------------------------------------------------------------------ outline
def R_edge(th):
    a = np.abs(th)
    r = np.full_like(th, 0.97)
    r = r * (1 - 0.07 * (a / TH) ** 2.2)
    r = r * (1 + 0.035 * np.sin(1.1 * th + 0.4))
    ae = np.sqrt(th * th + 0.014 ** 2)
    cut = 0.70 + 0.30 * np.clip(ae / 0.085, 0, 1.8)
    r = smin(r, cut, 0.045)
    a1 = (th + TH) / (2 * TH)
    lob = np.abs(np.sin(np.pi * a1 * 15 + 0.6))
    amp = 0.6 + 0.4 * np.abs(np.sin(a1 * 7.3 + 1))
    r = r * (1 - 0.030 * (1 - lob) ** 2 * amp)
    r = r * (1 + 0.006 * np.sin(th * 53 + 2) + 0.004 * np.sin(th * 97))
    a0 = TH - 0.16
    u = np.clip((a - a0) / (TH - a0), 0, 1)
    r = r * np.sqrt(np.clip(1 - u ** 2, 0, 1)) ** 0.9
    return r


# ------------------------------------------------------------------ stem path
STEM_L = 0.78
NTS_BASE = 1000


def stem_path():
    t = np.linspace(0, 1, NTS_BASE)
    al = np.radians(8 + 64 * t ** 1.5)
    dx, dy = np.sin(al), -np.cos(al)
    dt = STEM_L / (NTS_BASE - 1)
    cx = np.concatenate([[0], np.cumsum((dx[1:] + dx[:-1]) / 2 * dt)])
    cy = np.concatenate([[0], np.cumsum((dy[1:] + dy[:-1]) / 2 * dt)])
    px, py = np.cos(al), np.sin(al)
    w = 0.030 - 0.014 * t + 0.014 * (1 - smooth(t, 0, 0.12)) + 0.006 * smooth(t, 0.9, 1.0)
    return t, cx, cy, px, py, w


T1, SCX, SCY, SPX, SPY, SW = stem_path()

# bounding centre / radius for scale
_th = np.linspace(-TH, TH, 4000)
_R = R_edge(_th)
_ox, _oy = _R * np.sin(_th), _R * np.cos(_th)
_allx = np.concatenate([_ox, SCX - SPX * SW, SCX + SPX * SW])
_ally = np.concatenate([_oy, SCY - SPY * SW, SCY + SPY * SW])
CENTER = np.array([(_allx.max() + _allx.min()) / 2, (_ally.max() + _ally.min()) / 2, 0.0], np.float32)
RADIUS = float(np.sqrt((_allx - CENTER[0]) ** 2 + (_ally - CENTER[1]) ** 2).max())
S = 118.0 / (RADIUS * 1.12)

NTH = int(2 * TH * S * SS * 2.0)
NSJ = int(S * SS * 2.0)
print("S", S, "grid", NSJ, NTH, "radius", RADIUS, flush=True)

TH1 = np.linspace(-TH, TH, NTH)
S1 = np.linspace(0, 1, NSJ)
DTH = TH1[1] - TH1[0]
R1 = R_edge(TH1)
RP = np.gradient(R1, TH1)


# ------------------------------------------------------------------ blade geometry + texture
def build_blade():
    th = TH1.astype(np.float32)[None, :]
    s = S1.astype(np.float32)[:, None]
    R = R1.astype(np.float32)[None, :]
    r = s * R
    a = (th + TH) / (2 * TH)
    n0 = 9
    xw = a * n0 + 0.05 * np.sin(a * 41 + s * 6.0) + 0.035 * np.sin(a * 97 - s * 4.0 + 1.0)
    # --- geometry (pleats + broad undulation)
    pleat = 0.013 * s ** 1.2 * np.cos(2 * np.pi * xw) * (0.75 + 0.25 * np.cos(a * 5.1))
    und = 0.012 * s ** 2 * np.sin(th * 3 + 1.0) + 0.010 * s ** 3 * np.sin(a * 38 + 0.5)
    x = r * np.sin(th)
    y = r * np.cos(th)
    z = (pleat + und).astype(np.float32)
    P = np.stack([x, y, z], -1).astype(np.float32)

    # --- hierarchical dichotomous veins
    m = np.round(xw)
    f = xw - m
    mi = (m + 4).astype(np.int32)
    A = [0.25, 0.125, 0.0625, 0.03125]
    sk = [0.17, 0.36, 0.55, 0.73]
    terms = []
    for k in range(4):
        d = smooth(s, sk[k], sk[k] + 0.11)
        jit = table(k)[mi]
        terms.append((A[k] * d * (1 + 0.7 * jit)).astype(np.float32))
    dmin = np.full(xw.shape, 9.0, np.float32)
    for signs in itertools.product([-1, 1], repeat=4):
        off = signs[0] * terms[0] + signs[1] * terms[1] + signs[2] * terms[2] + signs[3] * terms[3]
        np.minimum(dmin, np.abs(f - off), out=dmin)
    arc = np.maximum(r, 0.03) * (2 * TH / n0) * S * SS
    wpx = SS * (1.25 - 0.70 * s)
    hw = np.minimum(0.5 * wpx / arc, 0.30)
    vein = np.clip(1 - (dmin / hw) ** 2, 0, 1).astype(np.float32)

    # --- colour
    deep = np.array([214, 146, 30], np.float32)
    gold = np.array([238, 186, 48], np.float32)
    bright = np.array([248, 207, 72], np.float32)
    pale = np.array([251, 224, 122], np.float32)
    t1 = smooth(s, 0.0, 0.55)[..., None]
    col = deep * (1 - t1) + gold * t1
    t2 = (smooth(s, 0.45, 0.92) * 0.75)[..., None]
    col = col * (1 - t2) + bright * t2
    t3 = (smooth(s, 0.93, 1.0) * 0.45)[..., None]
    col = col * (1 - t3) + pale * t3
    sec = 1 + 0.05 * table(7)[mi + 0] * 2 * (np.floor(xw) % 2 * 0 + 1)
    nz = (1 + 0.04 * np.sin(a * 5.3 + s * 3) + 0.03 * np.sin(a * 13 + s * 7 + 2)
          + 0.015 * np.sin(a * 47 + s * 19))
    col = col * (sec * nz)[..., None]
    col = col * (1 + 0.05 * np.cos(th) - 0.03)[..., None]
    vcol = np.array([200, 112, 22], np.float32)
    vv = (0.30 * vein * (0.55 + 0.45 * (1 - s)))[..., None]
    col = col * (1 - 0.18 * vv) * (1 - vv) + vcol * vv
    # speckles
    cs = 0.03
    cx_ = np.floor(x / cs).astype(np.float64)
    cy_ = np.floor(y / cs).astype(np.float64)
    h = (np.sin(cx_ * 127.1 + cy_ * 311.7) * 43758.5453) % 1.0
    ox = ((h * 17.3) % 1.0) * cs
    oy = ((h * 91.7) % 1.0) * cs
    dd = np.sqrt((x - cx_ * cs - ox) ** 2 + (y - cy_ * cs - oy) ** 2)
    dot = ((h > 0.996) * np.exp(-(dd / 0.0042) ** 2) * 0.55).astype(np.float32)[..., None]
    col = col * (1 - dot) + np.array([150, 92, 20], np.float32) * dot
    # rim
    cor = np.sqrt(1 + (RP / np.maximum(R1, 0.05)) ** 2).astype(np.float32)[None, :]
    rim = (R - r) / cor * S * SS
    dark = (1 - 0.16 * (1 - smooth(rim, 0.5, 2.6 * SS / 4 * 2)))[..., None]
    light = (1 + 0.035 * smooth(rim, 2.0, 5.0) * (1 - smooth(rim, 5.0, 16.0 * SS / 4)))[..., None]
    col = col * dark * light

    # --- bump tilt (d height / d arc along theta)
    Hb = 0.0016 * vein * (0.4 + 0.6 * (1 - s))
    tilt = (np.gradient(Hb, DTH, axis=1) / np.maximum(r, 0.02)).astype(np.float32)
    return P, np.clip(col, 0, 255).astype(np.float32), vein, tilt


def build_stem():
    pts, nrm, col = [], [], []
    NU = 70
    u = np.linspace(-1, 1, NU)[:, None]
    for sign in (1, -1):
        px = SCX[None, :] + u * SW[None, :] * SPX[None, :]
        py = SCY[None, :] + u * SW[None, :] * SPY[None, :]
        zz = sign * 0.85 * SW[None, :] * np.sqrt(np.clip(1 - u ** 2, 0, 1))
        nx = u * SPX[None, :]
        ny = u * SPY[None, :]
        nz = sign * np.sqrt(np.clip(1 - u ** 2, 0, 1)) * np.ones_like(px)
        pts.append(np.stack([px, py, zz], -1).reshape(-1, 3))
        nn = np.stack([nx, ny, nz], -1).reshape(-1, 3)
        nn /= np.maximum(np.linalg.norm(nn, axis=1, keepdims=True), 1e-6)
        nrm.append(nn)
        top = np.array([224, 154, 34.0])
        bot = np.array([186, 122, 30.0])
        tt = np.broadcast_to(T1[None, :], px.shape).reshape(-1, 1)
        c = top * (1 - tt) + bot * tt
        # lengthwise highlight ridge
        c = c * (1 + 0.06 * np.cos(np.broadcast_to(u, px.shape).reshape(-1, 1) * 3.0))
        col.append(c)
    return (np.concatenate(pts).astype(np.float32), np.concatenate(nrm).astype(np.float32),
            np.concatenate(col).astype(np.float32))


t0 = time.time()
BLADE_P, BLADE_C, BLADE_V, BLADE_TILT = build_blade()
STEM_P, STEM_N, STEM_C = build_stem()
print("texture built", round(time.time() - t0, 1), "s", flush=True)

LIGHT = np.array([-0.40, 0.55, 0.73], np.float32)
LIGHT /= np.linalg.norm(LIGHT)


def rot(yaw, pitch, roll):
    cy, sy = math.cos(yaw), math.sin(yaw)
    cp, sp = math.cos(pitch), math.sin(pitch)
    cr, sr = math.cos(roll), math.sin(roll)
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rx = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]])
    Rz = np.array([[cr, -sr, 0], [sr, cr, 0], [0, 0, 1]])
    return (Rz @ Rx @ Ry).astype(np.float32)


def deform(P, kx, ky, tw):
    x, y, z = P[..., 0], P[..., 1], P[..., 2]
    z2 = z + kx * x * x + ky * (y - 0.45) ** 2 + tw * x * (y - 0.3)
    return np.stack([x, y, z2], -1)


def lighting(col, n, pos, back, vein=None):
    V = np.array([0, 0, CAM], np.float32) - pos
    V /= np.linalg.norm(V, axis=-1, keepdims=True)
    n = np.where(back[..., None], -n, n)
    ndl = n @ LIGHT
    diff = 0.70 + 0.40 * np.clip(ndl, 0, 1)
    glow = np.clip(-ndl, 0, 1) * 0.35
    Rv = 2 * ndl[..., None] * n - LIGHT
    spec = np.clip(np.sum(Rv * V, -1), 0, 1) ** 22 * 0.20
    c = col
    if vein is not None:
        bk = back[..., None]
        pale = np.array([248, 214, 112], np.float32)
        c = np.where(bk, c * 0.86 + pale * 0.14, c)
        c = np.where(bk, c + vein[..., None] * 10.0, c)
    c = c * diff[..., None]
    c = c + glow[..., None] * np.array([255, 196, 70], np.float32) * 0.55
    c = c + spec[..., None] * np.array([255, 246, 215], np.float32)
    return np.clip(c, 0, 255)


def fill_holes(rgb, mask, iters=2):
    for _ in range(iters):
        m = mask.astype(np.float32)
        pm = np.pad(m, 1)
        cnt = sum(pm[1 + dy:1 + dy + W, 1 + dx:1 + dx + W] for dy in (-1, 0, 1) for dx in (-1, 0, 1)
                  if (dy, dx) != (0, 0))
        acc = np.zeros_like(rgb, np.float32)
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                if (dy, dx) == (0, 0):
                    continue
                sh = np.pad(rgb * m[..., None], ((1, 1), (1, 1), (0, 0)))[1 + dy:1 + dy + W, 1 + dx:1 + dx + W]
                acc += sh
        hole = (~mask) & (cnt >= 6)
        rgb[hole] = (acc[hole] / cnt[hole][:, None]).astype(np.uint8)
        mask = mask | hole
    return rgb, mask


def render_frame(yaw, pitch, roll, kx, ky, tw, full=False):
    M = rot(math.radians(yaw), math.radians(pitch), math.radians(roll))
    Q = (deform(BLADE_P, kx, ky, tw) - CENTER) @ M.T
    dth = np.gradient(Q, axis=1)
    ds = np.gradient(Q, axis=0)
    n = np.cross(dth, ds)
    ln = np.linalg.norm(n, axis=-1, keepdims=True)
    n = n / np.maximum(ln, 1e-12)
    n[:6] = n[6]
    th_hat = dth / np.maximum(np.linalg.norm(dth, axis=-1, keepdims=True), 1e-12)
    th_hat[:6] = th_hat[6]
    # geometric facing
    Vv = np.array([0, 0, CAM], np.float32) - Q
    Vv /= np.linalg.norm(Vv, axis=-1, keepdims=True)
    back = (np.sum(n * Vv, -1) < 0)
    nb = n - BLADE_TILT[..., None] * th_hat * np.where(back, -1.0, 1.0)[..., None]
    nb /= np.linalg.norm(nb, axis=-1, keepdims=True)
    cb = lighting(BLADE_C, nb, Q, back, BLADE_V)

    Qs = (deform(STEM_P, kx, ky, tw) - CENTER) @ M.T
    ns = STEM_N @ M.T
    Vs = np.array([0, 0, CAM], np.float32) - Qs
    Vs /= np.linalg.norm(Vs, axis=-1, keepdims=True)
    bks = (np.sum(ns * Vs, -1) < 0)
    cs_ = lighting(STEM_C, ns, Qs, bks)

    pos = np.concatenate([Q.reshape(-1, 3), Qs])
    col = np.concatenate([cb.reshape(-1, 3), cs_]).astype(np.uint8)
    pf = CAM / (CAM - pos[:, 2])
    X = W / 2 + pos[:, 0] * pf * S * SS
    Y = W / 2 - pos[:, 1] * pf * S * SS
    ix = np.rint(X).astype(np.int32)
    iy = np.rint(Y).astype(np.int32)
    ok = (ix >= 0) & (ix < W) & (iy >= 0) & (iy < W)
    idx = np.nonzero(ok)[0]
    order = np.argsort(pos[idx, 2], kind="stable")
    idx = idx[order]
    pix = iy[idx] * W + ix[idx]
    rgb = np.zeros((W * W, 3), np.uint8)
    mask = np.zeros(W * W, bool)
    rgb[pix] = col[idx]
    mask[pix] = True
    rgb = rgb.reshape(W, W, 3)
    mask = mask.reshape(W, W)
    rgb, mask = fill_holes(rgb, mask)
    rgba = np.dstack([rgb, (mask * 255).astype(np.uint8)])
    img = Image.fromarray(rgba, "RGBA")
    if full:
        return img
    return img.resize((CELL, CELL), Image.LANCZOS)


def params(i):
    t = 2 * math.pi * i / 24
    yaw = 360.0 * i / 24 + 8
    pitch = 28 * math.sin(2 * t + 0.5) + 6
    roll = 38 * math.sin(t + 0.9) + 8 * math.sin(3 * t)
    kx = 0.10 + 0.08 * math.sin(2 * t + 1.0)
    ky = 0.09 * math.sin(t + 2.0)
    tw = 0.14 * math.sin(3 * t)
    return yaw, pitch, roll, kx, ky, tw


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "test":
        img = render_frame(0, 0, 0, 0, 0, 0, full=True)
        bg = Image.new("RGBA", img.size, (255, 255, 255, 255))
        bg.alpha_composite(img)
        bg.convert("RGB").save("/home/claude/test_flat.png")
        sys.exit()
    sheet = Image.new("RGBA", (COLS * CELL, ROWS * CELL), (0, 0, 0, 0))
    worst = 999
    for i in range(24):
        t1_ = time.time()
        fr = render_frame(*params(i))
        bb = fr.getchannel("A").point(lambda v: 255 if v > 8 else 0).getbbox()
        m = min(bb[0], bb[1], CELL - bb[2], CELL - bb[3])
        worst = min(worst, m)
        print(i, bb, "margin", m, round(time.time() - t1_, 1), "s", flush=True)
        sheet.paste(fr, ((i % COLS) * CELL, (i // COLS) * CELL))
    print("min margin", worst)
    sheet.save("/mnt/user-data/outputs/ginkgo_leaf_sheet_24.png")
    bg = Image.new("RGBA", sheet.size, (38, 44, 52, 255))
    bg.alpha_composite(sheet)
    bg.convert("RGB").save("/home/claude/preview.png")
    print("done")
