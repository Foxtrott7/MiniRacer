import json
import math
import os
import subprocess
import wave
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "miniracer"
DATA = RES / "data" / "miniracer"
TMP_WAV = ROOT / "build" / "tmp_wav"

SR = 44100


def ensure_dirs():
    for d in [
        ASSETS / "sounds",
        ASSETS / "textures" / "entity",
        ASSETS / "textures" / "block",
        ASSETS / "textures" / "item",
        ASSETS / "items",
        ASSETS / "models" / "item",
        ASSETS / "models" / "block",
        ASSETS / "blockstates",
        ASSETS / "lang",
        DATA / "recipe",
        DATA / "loot_table" / "blocks",
        TMP_WAV,
    ]:
        d.mkdir(parents=True, exist_ok=True)


def write_ogg(name: str, samples: np.ndarray):
    peak = np.max(np.abs(samples))
    if peak > 1e-6:
        samples = samples / max(peak, 1.0) * 0.88
    pcm = np.clip(samples * 32767.0, -32768, 32767).astype(np.int16)
    wav_path = TMP_WAV / f"{name}.wav"
    ogg_path = ASSETS / "sounds" / f"{name}.ogg"
    with wave.open(str(wav_path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())
    subprocess.run(
        ["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav_path), "-c:a", "libvorbis", "-q:a", "5", str(ogg_path)],
        check=True,
    )


def synth_engine_loop(base_hz: float, two_stroke: bool, kart: bool, dur_s: float = 1.6) -> np.ndarray:
    """
    Synthesizes a seamless periodic combustion loop with integer cycle count so looping has zero click.
    """
    cycles = max(8, int(round(base_hz * dur_s)))
    n = int(round(cycles * SR / base_hz))
    t = np.linspace(0.0, cycles / base_hz, n, endpoint=False)
    phase = 2.0 * math.pi * base_hz * t

    sig = np.zeros(n, dtype=np.float64)
    if two_stroke:
        # Sharp, raspy 2-stroke expansion chamber bark (strong odd + high harmonics + metallic ring)
        for h in range(1, 14):
            amp = (1.0 / (h ** 0.85)) * (1.25 if h in (1, 2, 3, 5, 7) else 0.7)
            sig += amp * np.sin(h * phase + 0.15 * h)
        # Characteristic 2-stroke chamber buzz modulation
        sig *= 0.82 + 0.18 * np.sin(2.0 * phase)
        # Soft asymmetric clipping
        sig = np.tanh(sig * 1.45)
    else:
        # Deep, throaty 4-stroke single-cylinder thump (sub-octave + warm low-mid harmonics)
        sig += 0.55 * np.sin(0.5 * phase)
        for h in range(1, 10):
            amp = (1.0 / (h ** 1.15)) * (1.15 if h <= 3 else 0.65)
            sig += amp * np.sin(h * phase + 0.08 * h)
        sig = np.tanh(sig * 1.25)

    # Subtle filtered exhaust airflow noise (periodic via FFT smoothing)
    rng = np.random.default_rng(int(base_hz * 100) + (7 if two_stroke else 3))
    noise = rng.normal(0.0, 0.07 if kart else 0.05, n)
    # Periodic smoothing kernel
    k = np.hanning(9)
    k /= k.sum()
    noise = np.convolve(np.tile(noise, 3), k, mode="same")[n : 2 * n]
    sig = 0.88 * sig + noise

    # Crossfade boundaries for guaranteed zero-click loop
    fade = min(400, n // 10)
    win = np.linspace(0.0, 1.0, fade)
    out = sig.copy()
    out[:fade] = sig[:fade] * win + sig[-fade:] * (1.0 - win)
    return out


def generate_sounds():
    # Engine loops (12)
    configs = {
        "kart_4t_idle": (30.0, False, True),
        "kart_4t_mid": (62.0, False, True),
        "kart_4t_high": (108.0, False, True),
        "kart_2t_idle": (54.0, True, True),
        "kart_2t_mid": (128.0, True, True),
        "kart_2t_high": (215.0, True, True),
        "pitbike_4t_idle": (26.0, False, False),
        "pitbike_4t_mid": (58.0, False, False),
        "pitbike_4t_high": (118.0, False, False),
        "pitbike_2t_idle": (48.0, True, False),
        "pitbike_2t_mid": (118.0, True, False),
        "pitbike_2t_high": (205.0, True, False),
    }
    for name, (hz, ts, k) in configs.items():
        write_ogg(name, synth_engine_loop(hz, ts, k))

    # Starter crank + bark
    t = np.linspace(0.0, 0.65, int(SR * 0.65), endpoint=False)
    crank = (0.5 + 0.5 * np.sin(2 * math.pi * 11.0 * t)) * np.sin(2 * math.pi * 165.0 * t) * np.exp(-t * 2.2)
    bark = np.where(t > 0.28, np.tanh(np.sin(2 * math.pi * (85.0 + 90.0 * np.exp(-(t - 0.28) * 6.0)) * t) * 2.2) * np.exp(-(t - 0.28) * 5.0), 0.0)
    write_ogg("engine_start", 0.55 * crank + 0.85 * bark)

    # Exhaust pop / backfire
    rng = np.random.default_rng(42)
    t_pop = np.linspace(0.0, 0.22, int(SR * 0.22), endpoint=False)
    pop = (rng.normal(0, 0.9, len(t_pop)) * 0.55 + np.sin(2 * math.pi * 110.0 * t_pop) * 0.7) * np.exp(-t_pop * 26.0)
    write_ogg("exhaust_pop", np.tanh(pop * 1.8))

    # Sequential gear shift clunk
    t_sh = np.linspace(0.0, 0.14, int(SR * 0.14), endpoint=False)
    shift = (np.sin(2 * math.pi * 240.0 * t_sh) * 0.6 + np.sin(2 * math.pi * 680.0 * t_sh) * 0.35 + rng.normal(0, 0.2, len(t_sh))) * np.exp(-t_sh * 32.0)
    write_ogg("gear_shift", shift)

    # Tire screech loop (asphalt / epoxy)
    n_sc = int(SR * 1.2)
    t_sc = np.linspace(0.0, 1.2, n_sc, endpoint=False)
    sc_noise = rng.normal(0, 0.22, n_sc)
    screech = (
        0.42 * np.sin(2 * math.pi * 1040.0 * t_sc + 0.6 * np.sin(2 * math.pi * 19.0 * t_sc))
        + 0.30 * np.sin(2 * math.pi * 1580.0 * t_sc + 0.4 * np.sin(2 * math.pi * 27.0 * t_sc))
        + sc_noise
    )
    screech *= 0.85 + 0.15 * np.sin(2 * math.pi * 5.0 * t_sc)
    write_ogg("tire_screech", screech)

    # Dirt skid loop
    n_dk = int(SR * 1.2)
    dirt_raw = rng.normal(0, 0.7, n_dk)
    k_low = np.hanning(31); k_low /= k_low.sum()
    dirt_lo = np.convolve(np.tile(dirt_raw, 3), k_low, mode="same")[n_dk : 2 * n_dk]
    k_hi = np.hanning(7); k_hi /= k_hi.sum()
    dirt_hi = dirt_raw - np.convolve(np.tile(dirt_raw, 3), k_hi, mode="same")[n_dk : 2 * n_dk]
    write_ogg("dirt_skid", 0.7 * dirt_lo + 0.35 * dirt_hi)

    # Brake squeal
    t_br = np.linspace(0.0, 0.32, int(SR * 0.32), endpoint=False)
    brake = (np.sin(2 * math.pi * 2250.0 * t_br) * 0.45 + np.sin(2 * math.pi * 3120.0 * t_br) * 0.25) * np.sin(math.pi * t_br / 0.32)
    write_ogg("brake_squeal", brake)

    # Suspension landing thump
    t_su = np.linspace(0.0, 0.28, int(SR * 0.28), endpoint=False)
    susp = (np.sin(2 * math.pi * (95.0 * np.exp(-t_su * 7.0) + 35.0) * t_su) * 0.8 + rng.normal(0, 0.25, len(t_su))) * np.exp(-t_su * 14.0)
    write_ogg("suspension_land", np.tanh(susp * 1.4))

    # Crash thud
    t_cr = np.linspace(0.0, 0.35, int(SR * 0.35), endpoint=False)
    crash = (np.sin(2 * math.pi * 72.0 * t_cr) * 0.75 + rng.normal(0, 0.65, len(t_cr))) * np.exp(-t_cr * 12.0)
    write_ogg("crash_thud", np.tanh(crash * 1.6))

    # Wrench tune ratchet
    t_wr = np.linspace(0.0, 0.26, int(SR * 0.26), endpoint=False)
    wrench = np.zeros_like(t_wr)
    for click_t in (0.02, 0.08, 0.14):
        mask = t_wr >= click_t
        dt = t_wr[mask] - click_t
        wrench[mask] += (np.sin(2 * math.pi * 1450.0 * dt) + 0.5 * np.sin(2 * math.pi * 2900.0 * dt)) * np.exp(-dt * 70.0)
    write_ogg("wrench_tune", wrench)

    # Start beep / Start GO / Lap / Best Lap
    t_sb = np.linspace(0.0, 0.22, int(SR * 0.22), endpoint=False)
    write_ogg("start_beep", np.sin(2 * math.pi * 587.33 * t_sb) * np.exp(-t_sb * 9.0) * 0.7)

    t_sg = np.linspace(0.0, 0.55, int(SR * 0.55), endpoint=False)
    write_ogg("start_go", (np.sin(2 * math.pi * 880.0 * t_sg) + 0.4 * np.sin(2 * math.pi * 1318.5 * t_sg)) * np.exp(-t_sg * 4.5) * 0.75)

    t_lp = np.linspace(0.0, 0.45, int(SR * 0.45), endpoint=False)
    lap = np.where(t_lp < 0.16, np.sin(2 * math.pi * 659.25 * t_lp), np.sin(2 * math.pi * 880.0 * t_lp)) * np.exp(-t_lp * 4.0)
    write_ogg("lap_complete", lap * 0.7)

    t_bl = np.linspace(0.0, 0.65, int(SR * 0.65), endpoint=False)
    best = np.where(t_bl < 0.15, np.sin(2 * math.pi * 659.25 * t_bl),
                    np.where(t_bl < 0.30, np.sin(2 * math.pi * 880.0 * t_bl), np.sin(2 * math.pi * 1174.66 * t_bl))) * np.exp(-t_bl * 3.0)
    write_ogg("best_lap", best * 0.75)

    # Write sounds.json
    sounds_json = {}
    for s in list(configs.keys()) + [
        "engine_start", "exhaust_pop", "gear_shift", "tire_screech", "dirt_skid",
        "brake_squeal", "suspension_land", "crash_thud", "wrench_tune",
        "start_beep", "start_go", "lap_complete", "best_lap"
    ]:
        sounds_json[s] = {"sounds": [{"name": f"miniracer:{s}", "stream": False}]}
    (ASSETS / "sounds.json").write_text(json.dumps(sounds_json, indent=2), encoding="utf-8")


def generate_entity_and_icon_textures():
    # Mod Icon (128x128)
    icon = Image.new("RGBA", (128, 128), (18, 22, 30, 255))
    d = ImageDraw.Draw(icon)
    # Checkered top/bottom border
    for i in range(16):
        c1 = (240, 244, 248, 255) if i % 2 == 0 else (24, 28, 34, 255)
        c2 = (24, 28, 34, 255) if i % 2 == 0 else (240, 244, 248, 255)
        d.rectangle([i * 8, 0, i * 8 + 7, 11], fill=c1)
        d.rectangle([i * 8, 116, i * 8 + 7, 127], fill=c2)
    # Stylized Kart & Pitbike silhouette badge
    d.rounded_rectangle([14, 26, 114, 102], radius=12, fill=(28, 34, 46, 255), outline=(230, 50, 45, 255), width=3)
    d.rectangle([26, 56, 102, 74], fill=(230, 50, 45, 255))
    d.polygon([(78, 44), (106, 56), (106, 74), (78, 74)], fill=(255, 115, 0, 255))
    d.ellipse([24, 68, 48, 92], fill=(20, 22, 26, 255), outline=(210, 218, 226, 255), width=3)
    d.ellipse([80, 68, 104, 92], fill=(20, 22, 26, 255), outline=(210, 218, 226, 255), width=3)
    d.rectangle([38, 36, 56, 56], fill=(245, 245, 245, 255))
    icon.save(ASSETS / "icon.png")

    # Kart 64x64 UV texture (aligned with KartModel texOffs)
    k = Image.new("RGBA", (64, 64), (210, 210, 210, 255))
    kd = ImageDraw.Draw(k)
    # Neutral white/light-gray shaded bodywork region (top-left 0..35, 0..30) for vibrant RGB tinting
    kd.rectangle([0, 0, 35, 30], fill=(242, 244, 248, 255))
    for x in range(0, 36, 4):
        kd.line([x, 0, x, 30], fill=(224, 228, 234, 255))
    # Metallic chassis/engine (36..63, 0..39)
    kd.rectangle([36, 0, 63, 39], fill=(120, 126, 136, 255))
    kd.rectangle([38, 2, 60, 18], fill=(165, 172, 182, 255))
    # Emissive headlight patch (52..58, 0..4)
    kd.rectangle([52, 0, 58, 4], fill=(255, 255, 255, 255))
    # Seat & dark carbon (34..63, 20..35)
    kd.rectangle([34, 20, 56, 35], fill=(38, 42, 48, 255))
    # Exhaust metallic (20..38, 40..51)
    kd.rectangle([20, 40, 38, 51], fill=(170, 176, 184, 255))
    # Rubber slick tires (0..36, 52..63)
    kd.rectangle([0, 52, 36, 63], fill=(26, 28, 32, 255))
    for y in range(52, 64, 3):
        kd.line([0, y, 36, y], fill=(40, 43, 48, 255))
    # Rims (neutral white so rimColor tints cleanly, 40..63, 50..63)
    kd.rectangle([40, 50, 63, 63], fill=(235, 238, 242, 255))
    k.save(ASSETS / "textures" / "entity" / "kart.png")

    # Pitbike 64x64 UV texture (aligned with PitbikeModel texOffs)
    p = Image.new("RGBA", (64, 64), (210, 210, 210, 255))
    pd = ImageDraw.Draw(p)
    # Neutral white/gray plastics region (0..33, 0..32)
    pd.rectangle([0, 0, 33, 32], fill=(242, 244, 248, 255))
    # Seat dark grip (28..48, 22..32)
    pd.rectangle([28, 22, 48, 32], fill=(32, 35, 40, 255))
    # Engine alloy (34..63, 0..21)
    pd.rectangle([34, 0, 63, 21], fill=(155, 162, 172, 255))
    # Emissive headlight (52..58, 0..4)
    pd.rectangle([52, 0, 58, 4], fill=(255, 255, 255, 255))
    # Forks & bars (48..63, 20..39)
    pd.rectangle([48, 20, 63, 39], fill=(225, 228, 234, 255))
    # Exhaust titanium (20..36, 36..45)
    pd.rectangle([20, 36, 36, 45], fill=(182, 186, 192, 255))
    # Tires (0..30, 44..63)
    pd.rectangle([0, 44, 30, 63], fill=(24, 26, 30, 255))
    # Rims (34..63, 46..63)
    pd.rectangle([34, 46, 63, 63], fill=(236, 238, 242, 255))
    p.save(ASSETS / "textures" / "entity" / "pitbike.png")


def noise_block(base_rgb, spread=8, seed=1, size=16):
    rng = np.random.default_rng(seed)
    arr = np.zeros((size, size, 4), dtype=np.uint8)
    for c in range(3):
        arr[:, :, c] = np.clip(base_rgb[c] + rng.integers(-spread, spread + 1, (size, size)), 0, 255)
    arr[:, :, 3] = 255
    return Image.fromarray(arr, "RGBA")


def generate_block_textures_and_models():
    # 1. Racing Asphalt
    asp = noise_block((38, 41, 46), 7, 11)
    asp.save(ASSETS / "textures" / "block" / "racing_asphalt.png")

    # 2. Indoor Epoxy Floor (glossy dark slate with subtle reflection diagonal)
    epo = noise_block((44, 52, 62), 4, 12)
    ed = ImageDraw.Draw(epo)
    ed.line([0, 15, 15, 0], fill=(64, 76, 90, 255))
    ed.line([0, 7, 7, 0], fill=(56, 66, 78, 255))
    epo.save(ASSETS / "textures" / "block" / "indoor_epoxy_floor.png")

    # 3. Kerb Red/White & Blue/White
    for cname, rgb in [("red", (218, 38, 36)), ("blue", (32, 96, 218))]:
        img = Image.new("RGBA", (16, 16), (240, 242, 245, 255))
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, 7, 15], fill=(*rgb, 255))
        d.rectangle([0, 13, 15, 15], fill=(42, 45, 50, 255))
        img.save(ASSETS / "textures" / "block" / f"kerb_{cname}_white.png")

    # 4. Tire Barrier
    tb = noise_block((28, 30, 34), 5, 15)
    tbd = ImageDraw.Draw(tb)
    tbd.rectangle([0, 4, 15, 5], fill=(220, 40, 38, 255))
    tbd.rectangle([0, 10, 15, 11], fill=(235, 238, 242, 255))
    tb.save(ASSETS / "textures" / "block" / "tire_barrier.png")

    # 5. Start/Finish Line (checkered flag)
    sf = Image.new("RGBA", (16, 16), (242, 244, 248, 255))
    sfd = ImageDraw.Draw(sf)
    for x in range(0, 16, 4):
        for y in range(0, 16, 4):
            if ((x // 4) + (y // 4)) % 2 == 0:
                sfd.rectangle([x, y, x + 3, y + 3], fill=(26, 28, 32, 255))
    sf.save(ASSETS / "textures" / "block" / "start_finish_line.png")

    # 6. Sector Checkpoint (asphalt + yellow timing strip)
    sec = noise_block((38, 41, 46), 6, 17)
    sd = ImageDraw.Draw(sec)
    sd.rectangle([0, 6, 15, 9], fill=(245, 196, 28, 255))
    sec.save(ASSETS / "textures" / "block" / "sector_checkpoint.png")

    # 7. Pit Lane Floor (dark concrete with yellow hazard border)
    pit = noise_block((58, 62, 68), 5, 18)
    pd = ImageDraw.Draw(pit)
    pd.rectangle([0, 0, 15, 1], fill=(235, 180, 24, 255))
    pd.rectangle([0, 14, 15, 15], fill=(235, 180, 24, 255))
    pit.save(ASSETS / "textures" / "block" / "pit_lane_floor.png")

    # 8. Dirt Track Surface (packed MX clay-brown)
    dirt = noise_block((124, 78, 44), 12, 19)
    dirt.save(ASSETS / "textures" / "block" / "dirt_track_surface.png")

    # 9. Vehicle Workbench (top/side/front)
    wb_top = noise_block((52, 58, 68), 5, 20)
    wtd = ImageDraw.Draw(wb_top)
    wtd.rectangle([1, 1, 14, 14], outline=(230, 145, 25, 255))
    wtd.rectangle([4, 4, 11, 11], fill=(74, 82, 94, 255))
    wb_top.save(ASSETS / "textures" / "block" / "vehicle_workbench_top.png")

    wb_side = noise_block((44, 49, 58), 5, 21)
    wsd = ImageDraw.Draw(wb_side)
    wsd.rectangle([0, 0, 15, 3], fill=(215, 48, 40, 255))
    wsd.rectangle([2, 6, 13, 13], fill=(32, 36, 42, 255))
    wb_side.save(ASSETS / "textures" / "block" / "vehicle_workbench_side.png")

    wb_front = noise_block((44, 49, 58), 5, 22)
    wfd = ImageDraw.Draw(wb_front)
    wfd.rectangle([0, 0, 15, 3], fill=(215, 48, 40, 255))
    wfd.rectangle([3, 5, 12, 9], fill=(80, 165, 220, 255))
    wfd.rectangle([3, 11, 12, 14], fill=(165, 172, 180, 255))
    wb_front.save(ASSETS / "textures" / "block" / "vehicle_workbench_front.png")

    # 10. Start Light Gantry stages 0..6
    for stage in range(7):
        g = Image.new("RGBA", (16, 16), (26, 28, 34, 255))
        gd = ImageDraw.Draw(g)
        gd.rectangle([1, 2, 14, 13], fill=(16, 18, 22, 255), outline=(90, 96, 108, 255))
        if stage == 6:
            gd.ellipse([5, 5, 10, 10], fill=(35, 245, 75, 255))
        elif stage > 0:
            gd.ellipse([5, 5, 10, 10], fill=(255, 32, 32, 255))
        else:
            gd.ellipse([5, 5, 10, 10], fill=(55, 24, 24, 255))
        g.save(ASSETS / "textures" / "block" / f"start_light_gantry_{stage}.png")

    # Block models + blockstates
    cube_blocks = [
        "racing_asphalt", "indoor_epoxy_floor", "start_finish_line", "pit_lane_floor", "dirt_track_surface"
    ]
    for b in cube_blocks:
        (ASSETS / "models" / "block" / f"{b}.json").write_text(json.dumps({
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"miniracer:block/{b}"}
        }, indent=2), encoding="utf-8")
        (ASSETS / "blockstates" / f"{b}.json").write_text(json.dumps({
            "variants": {"": {"model": f"miniracer:block/{b}"}}
        }, indent=2), encoding="utf-8")

    # Directional Kerbs
    for b in ["kerb_red_white", "kerb_blue_white"]:
        (ASSETS / "models" / "block" / f"{b}.json").write_text(json.dumps({
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"miniracer:block/{b}"}
        }, indent=2), encoding="utf-8")
        (ASSETS / "blockstates" / f"{b}.json").write_text(json.dumps({
            "variants": {
                "facing=north": {"model": f"miniracer:block/{b}"},
                "facing=east": {"model": f"miniracer:block/{b}", "y": 90},
                "facing=south": {"model": f"miniracer:block/{b}", "y": 180},
                "facing=west": {"model": f"miniracer:block/{b}", "y": 270},
            }
        }, indent=2), encoding="utf-8")

    # Tire Barrier (custom stacked tire model)
    (ASSETS / "models" / "block" / "tire_barrier.json").write_text(json.dumps({
        "parent": "minecraft:block/block",
        "textures": {
            "all": "miniracer:block/tire_barrier",
            "particle": "miniracer:block/tire_barrier"
        },
        "elements": [
            {"from": [2, 0, 2], "to": [14, 7, 14], "faces": {f: {"texture": "#all"} for f in ["north","south","east","west","up","down"]}},
            {"from": [2.5, 7, 2.5], "to": [13.5, 14, 13.5], "faces": {f: {"texture": "#all"} for f in ["north","south","east","west","up","down"]}}
        ]
    }, indent=2), encoding="utf-8")
    (ASSETS / "blockstates" / "tire_barrier.json").write_text(json.dumps({
        "variants": {"": {"model": "miniracer:block/tire_barrier"}}
    }, indent=2), encoding="utf-8")

    # Sector Checkpoint
    (ASSETS / "models" / "block" / "sector_checkpoint.json").write_text(json.dumps({
        "parent": "minecraft:block/cube_all",
        "textures": {"all": "miniracer:block/sector_checkpoint"}
    }, indent=2), encoding="utf-8")
    (ASSETS / "blockstates" / "sector_checkpoint.json").write_text(json.dumps({
        "variants": {
            "sector=1": {"model": "miniracer:block/sector_checkpoint"},
            "sector=2": {"model": "miniracer:block/sector_checkpoint"},
            "sector=3": {"model": "miniracer:block/sector_checkpoint"},
        }
    }, indent=2), encoding="utf-8")

    # Start Light Gantry (stages 0..6)
    gantry_variants = {}
    for stage in range(7):
        (ASSETS / "models" / "block" / f"start_light_gantry_{stage}.json").write_text(json.dumps({
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"miniracer:block/start_light_gantry_{stage}"}
        }, indent=2), encoding="utf-8")
        gantry_variants[f"stage={stage}"] = {"model": f"miniracer:block/start_light_gantry_{stage}"}
    (ASSETS / "blockstates" / "start_light_gantry.json").write_text(json.dumps({
        "variants": gantry_variants
    }, indent=2), encoding="utf-8")

    # Vehicle Workbench (orientable)
    (ASSETS / "models" / "block" / "vehicle_workbench.json").write_text(json.dumps({
        "parent": "minecraft:block/orientable",
        "textures": {
            "top": "miniracer:block/vehicle_workbench_top",
            "front": "miniracer:block/vehicle_workbench_front",
            "side": "miniracer:block/vehicle_workbench_side"
        }
    }, indent=2), encoding="utf-8")
    (ASSETS / "blockstates" / "vehicle_workbench.json").write_text(json.dumps({
        "variants": {
            "facing=north": {"model": "miniracer:block/vehicle_workbench"},
            "facing=east": {"model": "miniracer:block/vehicle_workbench", "y": 90},
            "facing=south": {"model": "miniracer:block/vehicle_workbench", "y": 180},
            "facing=west": {"model": "miniracer:block/vehicle_workbench", "y": 270},
        }
    }, indent=2), encoding="utf-8")


def draw_item_icon(name: str, accent: tuple[int, int, int], category: str):
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    if name == "kart":
        d.rounded_rectangle([4, 15, 27, 22], radius=2, fill=(225, 45, 42, 255))
        d.rectangle([12, 9, 17, 15], fill=(35, 38, 44, 255))
        d.rectangle([22, 13, 28, 17], fill=(245, 245, 245, 255))
        d.ellipse([4, 19, 11, 26], fill=(24, 26, 30, 255), outline=(190, 195, 205, 255))
        d.ellipse([20, 19, 27, 26], fill=(24, 26, 30, 255), outline=(190, 195, 205, 255))
    elif name == "pitbike":
        d.line([8, 21, 14, 12, 23, 13, 25, 21], fill=(255, 110, 0, 255), width=3)
        d.line([20, 8, 25, 21], fill=(210, 216, 224, 255), width=2)
        d.rectangle([11, 15, 18, 20], fill=(155, 162, 172, 255))
        d.ellipse([3, 17, 12, 26], fill=(22, 24, 28, 255), outline=(210, 215, 222, 255), width=2)
        d.ellipse([20, 17, 29, 26], fill=(22, 24, 28, 255), outline=(210, 215, 222, 255), width=2)
    elif name == "handbook":
        d.rounded_rectangle([5, 4, 26, 27], radius=2, fill=(26, 52, 92, 255), outline=(235, 195, 65, 255), width=2)
        d.line([9, 5, 9, 26], fill=(235, 195, 65, 255), width=2)
        d.rectangle([13, 9, 23, 13], fill=(235, 65, 55, 255))
        d.line([13, 17, 23, 17], fill=(240, 244, 248, 255), width=2)
        d.line([13, 21, 21, 21], fill=(200, 210, 220, 255), width=2)
    elif name == "racing_wrench":
        d.line([7, 25, 23, 9], fill=(185, 192, 202, 255), width=4)
        d.ellipse([20, 5, 28, 13], fill=(225, 60, 45, 255))
        d.rectangle([23, 6, 28, 9], fill=(0, 0, 0, 0))
    elif name in ("indoor_track_tool", "outdoor_track_tool"):
        bg = (40, 130, 225, 255) if "indoor" in name else (45, 175, 85, 255)
        d.rounded_rectangle([4, 4, 27, 27], radius=5, fill=bg, outline=(245, 245, 245, 255), width=2)
        d.arc([7, 8, 24, 24], 0, 360, fill=(32, 34, 38, 255), width=4)
        d.line([15, 7, 15, 11], fill=(255, 215, 0, 255), width=2)
    elif category in ("chassis", "frame"):
        d.polygon([(5, 20), (11, 11), (24, 11), (27, 20), (16, 22)], outline=accent + (255,), width=3)
        d.line([11, 11, 17, 21], fill=(185, 192, 202, 255), width=2)
    elif category == "engine":
        d.rounded_rectangle([7, 11, 24, 24], radius=2, fill=(135, 142, 152, 255), outline=(65, 70, 78, 255))
        d.rectangle([10, 6, 20, 12], fill=accent + (255,))
        d.line([11, 8, 19, 8], fill=(235, 238, 242, 255))
    elif category == "tires":
        d.ellipse([6, 6, 25, 25], fill=(24, 26, 30, 255), outline=accent + (255,), width=2)
        d.ellipse([11, 11, 20, 20], fill=(195, 202, 210, 255))
        d.ellipse([14, 14, 17, 17], fill=(40, 44, 52, 255))
    elif category == "brakes":
        d.ellipse([6, 6, 25, 25], fill=(178, 184, 194, 255), outline=(95, 100, 110, 255))
        d.ellipse([12, 12, 19, 19], fill=(45, 48, 54, 255))
        d.rectangle([19, 6, 26, 15], fill=accent + (255,))
    elif category == "exhaust":
        d.line([5, 22, 14, 18, 21, 11], fill=(165, 170, 178, 255), width=3)
        d.rounded_rectangle([17, 7, 28, 14], radius=2, fill=accent + (255,))
    elif category == "bodywork":
        d.polygon([(4, 20), (10, 9), (25, 11), (28, 21)], fill=accent + (255,), outline=(245, 245, 245, 255))
        d.line([11, 14, 23, 15], fill=(255, 255, 255, 255), width=2)
    elif category == "drivetrain":
        d.ellipse([5, 10, 17, 22], outline=accent + (255,), width=3)
        d.ellipse([18, 12, 27, 21], outline=(205, 212, 220, 255), width=2)
        d.line([11, 10, 22, 12], fill=(225, 228, 234, 255))
        d.line([11, 22, 22, 21], fill=(225, 228, 234, 255))
    elif category == "suspension":
        d.line([10, 5, 10, 26], fill=accent + (255,), width=3)
        d.line([21, 5, 21, 26], fill=accent + (255,), width=3)
        d.rectangle([8, 7, 23, 11], fill=(50, 54, 62, 255))
        d.rectangle([13, 14, 18, 22], fill=(225, 185, 35, 255))

    img.save(ASSETS / "textures" / "item" / f"{name}.png")


ALL_PART_IDS = {
    # Kart parts
    "kart_chassis_steel_standard": ("chassis", (140, 148, 160), "Stahl-Standardrahmen", "Steel Standard Chassis"),
    "kart_chassis_chromoly_light": ("chassis", (70, 170, 240), "Chromoly Leichtbau-Chassis", "Chromoly Light Chassis"),
    "kart_chassis_carbon_pro": ("chassis", (45, 48, 56), "Carbon Pro Monocoque", "Carbon Pro Chassis"),
    "kart_chassis_drift_spec": ("chassis", (190, 55, 245), "Drift-Spec Rohrrahmen", "Drift-Spec Chassis"),
    "kart_engine_200cc_4t": ("engine", (170, 176, 185), "200cc 4-Takt Motor (9 PS)", "200cc 4-Stroke Engine"),
    "kart_engine_270cc_4t": ("engine", (235, 155, 35), "270cc 4-Takt Motor (13.5 PS)", "270cc 4-Stroke Engine"),
    "kart_engine_125cc_2t_rotax": ("engine", (225, 45, 45), "125cc 2-Takt Rotax Max (30 PS)", "125cc 2-Stroke Rotax Max"),
    "kart_engine_125cc_2t_kz": ("engine", (35, 215, 110), "125cc 2-Takt KZ Shifter (46 PS)", "125cc 2-Stroke KZ Shifter"),
    "kart_tires_slick_hard": ("tires", (145, 150, 160), "Kart Slicks Hart", "Kart Hard Slicks"),
    "kart_tires_slick_medium": ("tires", (240, 185, 35), "Kart Slicks Medium", "Kart Medium Slicks"),
    "kart_tires_slick_soft": ("tires", (230, 50, 48), "Kart Slicks Weich", "Kart Soft Slicks"),
    "kart_tires_rain_wet": ("tires", (45, 155, 245), "Kart Regenreifen", "Kart Rain Tires"),
    "kart_tires_drift_compound": ("tires", (190, 55, 245), "Kart Drift-Compound Reifen", "Kart Drift Compound Tires"),
    "kart_brakes_mech_rear": ("brakes", (145, 150, 160), "Mechanische Hinterradbremse", "Mechanical Rear Brake"),
    "kart_brakes_hyd_vented": ("brakes", (235, 130, 35), "Hydraulische Scheibenbremse", "Hydraulic Vented Brakes"),
    "kart_brakes_dual_race": ("brakes", (230, 50, 48), "Dual-Keramik Rennbremse", "Dual Ceramic Race Brakes"),
    "kart_exhaust_stock": ("exhaust", (125, 130, 138), "Serien-Auspuff", "Stock Muffler"),
    "kart_exhaust_sport": ("exhaust", (235, 155, 35), "Sport-Resonanzrohr", "Sport Exhaust Pipe"),
    "kart_exhaust_race_expansion": ("exhaust", (75, 185, 245), "Titan Expansionskammer", "Titanium Race Expansion"),
    "kart_bodywork_naked": ("bodywork", (160, 166, 176), "Klassik Verkleidung", "Classic Naked Bodywork"),
    "kart_bodywork_sidepods": ("bodywork", (225, 50, 48), "Sport Seitenkaesten-Kit", "Sport Sidepods Kit"),
    "kart_bodywork_pro_aero": ("bodywork", (35, 215, 110), "Pro Aero-Bodykit + Heckfluegel", "Pro Aero Bodykit & Wing"),
    "kart_drivetrain_short": ("drivetrain", (235, 155, 35), "Kurze Sprint-Uebersetzung", "Short Sprint Ratio"),
    "kart_drivetrain_balanced": ("drivetrain", (75, 175, 240), "Ausgewogene Uebersetzung", "Balanced Drivetrain"),
    "kart_drivetrain_long": ("drivetrain", (170, 90, 245), "Lange Topspeed-Uebersetzung", "Long Top-Speed Ratio"),
    "kart_drivetrain_seq_6speed": ("drivetrain", (230, 50, 48), "6-Gang Schaltgetriebe", "6-Speed Sequential Gearbox"),
    # Pitbike parts
    "pitbike_frame_steel_cradle": ("frame", (145, 152, 162), "Pitbike Stahl-Rohrrahmen", "Pitbike Steel Cradle Frame"),
    "pitbike_frame_alu_twin_spar": ("frame", (75, 175, 240), "Pitbike Alu Twin-Spar Rahmen", "Pitbike Alu Twin-Spar Frame"),
    "pitbike_frame_cnc_pro_race": ("frame", (235, 185, 35), "Pitbike CNC Werksrahmen", "Pitbike CNC Pro Frame"),
    "pitbike_engine_110cc_4t": ("engine", (150, 156, 166), "110cc 4-Takt Pitbike-Motor", "110cc 4-Stroke Engine"),
    "pitbike_engine_125cc_4t": ("engine", (75, 175, 240), "125cc 4-Takt Pitbike-Motor", "125cc 4-Stroke Engine"),
    "pitbike_engine_140cc_4t_oil": ("engine", (235, 155, 35), "140cc YX Oelgekuehlt", "140cc Oil-Cooled Engine"),
    "pitbike_engine_160cc_4t_4v": ("engine", (255, 105, 0), "160cc 4-Ventil Daytona Motor", "160cc 4V Daytona Engine"),
    "pitbike_engine_190cc_4t_race": ("engine", (230, 50, 48), "190cc 5-Gang Race Motor", "190cc 5-Speed Race Engine"),
    "pitbike_engine_85cc_2t_mx": ("engine", (35, 215, 110), "85cc 2-Takt MX Factory Motor", "85cc 2-Stroke MX Engine"),
    "pitbike_tires_supermoto_slick": ("tires", (255, 110, 0), "Pitbike Supermoto Slicks", "Supermoto Slick Tires"),
    "pitbike_tires_mx_knobby": ("tires", (135, 92, 52), "Pitbike MX Stollenreifen", "MX Knobby Dirt Tires"),
    "pitbike_tires_dual_sport": ("tires", (145, 150, 160), "Pitbike Dual-Sport Reifen", "Dual-Sport Tires"),
    "pitbike_tires_rain_supermoto": ("tires", (45, 155, 245), "Pitbike Supermoto Regenreifen", "Rain Supermoto Tires"),
    "pitbike_suspension_standard_fork": ("suspension", (150, 156, 165), "Standard Telegabel", "Standard Fork & Shock"),
    "pitbike_suspension_usd_nitro": ("suspension", (235, 155, 35), "USD Upside-Down + Nitro Shock", "USD Fork & Nitro Shock"),
    "pitbike_suspension_pro_race": ("suspension", (235, 200, 35), "Ohlins / Marzocchi Pro Fahrwerk", "Pro Race Suspension"),
    "pitbike_brakes_standard_disc": ("brakes", (145, 150, 160), "190mm Standard-Bremsscheibe", "190mm Standard Disc"),
    "pitbike_brakes_wave_oversized": ("brakes", (255, 110, 0), "220mm Wave Floating Disc", "220mm Wave Floating Disc"),
    "pitbike_brakes_radial_race": ("brakes", (230, 50, 48), "4-Kolben Radial Rennbremse", "4-Piston Radial Brake"),
    "pitbike_exhaust_stock": ("exhaust", (125, 130, 138), "Pitbike Serien-Endtopf", "Pitbike Stock Silencer"),
    "pitbike_exhaust_big_bore": ("exhaust", (255, 110, 0), "Big-Bore Shorty Endtopf", "Big-Bore Shorty Exhaust"),
    "pitbike_exhaust_titanium_race": ("exhaust", (75, 185, 245), "Titan Factory Renn-Auspuff", "Titanium Race Exhaust"),
    "pitbike_bodywork_crf50": ("bodywork", (225, 45, 45), "CRF50 Klassik-Plastics", "CRF50 Classic Kit"),
    "pitbike_bodywork_modern_mx": ("bodywork", (35, 215, 110), "Modern MX Factory Kit", "Modern MX Kit"),
    "pitbike_bodywork_supermoto_kit": ("bodywork", (255, 110, 0), "Supermoto Kit + Handguards", "Supermoto Kit & Handguards"),
}

BLOCK_NAMES = {
    "vehicle_workbench": ("Fahrzeug-Montagebank", "Vehicle Assembly Workbench"),
    "racing_asphalt": ("Rennstrecken-Asphalt", "Racing Asphalt"),
    "indoor_epoxy_floor": ("Indoor Epoxy-Rennboden", "Indoor Epoxy Track Floor"),
    "kerb_red_white": ("Kerb (Rot/Weiss)", "Red/White Racing Kerb"),
    "kerb_blue_white": ("Kerb (Blau/Weiss)", "Blue/White Racing Kerb"),
    "tire_barrier": ("Reifenstapel-Barriere", "Tire Wall Barrier"),
    "start_finish_line": ("Start-/Ziellinie", "Start/Finish Line"),
    "sector_checkpoint": ("Sektor-Zeitmessung", "Sector Timing Strip"),
    "start_light_gantry": ("Startampel-Bruecke", "Start Light Gantry"),
    "pit_lane_floor": ("Boxengassen-Boden", "Pit Lane Floor"),
    "dirt_track_surface": ("Dirt / MX Lehmboden", "MX Dirt Track Surface"),
}


def generate_items_and_jsons():
    standalone_items = {
        "kart": ("kart", (225, 45, 42), "MiniRacer Rennkart", "MiniRacer Racing Kart"),
        "pitbike": ("pitbike", (255, 110, 0), "MiniRacer Pitbike", "MiniRacer Pitbike"),
        "handbook": ("tool", (35, 95, 185), "MiniRacer Motorsport-Handbuch", "MiniRacer Motorsport Handbook"),
        "racing_wrench": ("tool", (225, 60, 45), "Motorsport-Schraubenschluessel", "Motorsport Racing Wrench"),
        "indoor_track_tool": ("tool", (40, 130, 225), "Indoor-Strecken Generator & Teleporter", "Indoor Track Builder & Teleporter"),
        "outdoor_track_tool": ("tool", (45, 175, 85), "Outdoor GP-Strecken Generator & Teleporter", "Outdoor GP Track Builder & Teleporter"),
    }

    for name, (cat, col, _, _) in standalone_items.items():
        draw_item_icon(name, col, cat)
        (ASSETS / "models" / "item" / f"{name}.json").write_text(json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"miniracer:item/{name}"}
        }, indent=2), encoding="utf-8")
        (ASSETS / "items" / f"{name}.json").write_text(json.dumps({
            "model": {"type": "minecraft:model", "model": f"miniracer:item/{name}"}
        }, indent=2), encoding="utf-8")

    for name, (cat, col, _, _) in ALL_PART_IDS.items():
        draw_item_icon(name, col, cat)
        (ASSETS / "models" / "item" / f"{name}.json").write_text(json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"miniracer:item/{name}"}
        }, indent=2), encoding="utf-8")
        (ASSETS / "items" / f"{name}.json").write_text(json.dumps({
            "model": {"type": "minecraft:model", "model": f"miniracer:item/{name}"}
        }, indent=2), encoding="utf-8")

    for bname in BLOCK_NAMES:
        block_model = f"miniracer:block/{bname}_0" if bname == "start_light_gantry" else f"miniracer:block/{bname}"
        (ASSETS / "models" / "item" / f"{bname}.json").write_text(json.dumps({
            "parent": block_model
        }, indent=2), encoding="utf-8")
        (ASSETS / "items" / f"{bname}.json").write_text(json.dumps({
            "model": {"type": "minecraft:model", "model": f"miniracer:item/{bname}"}
        }, indent=2), encoding="utf-8")

        # Block loot table
        (DATA / "loot_table" / "blocks" / f"{bname}.json").write_text(json.dumps({
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": f"miniracer:{bname}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]
            }],
            "random_sequence": f"miniracer:blocks/{bname}"
        }, indent=2), encoding="utf-8")

    # Lang DE + EN
    de = {
        "itemGroup.miniracer": "MiniRacer Motorsport",
        "entity.miniracer.kart": "Rennkart",
        "entity.miniracer.pitbike": "Pitbike",
        "key.category.miniracer.controls": "MiniRacer Steuerung",
        "key.miniracer.shift_up": "Hochschalten",
        "key.miniracer.shift_down": "Runterschalten",
        "key.miniracer.toggle_autoshift": "Automatik / Manuell umschalten",
        "key.miniracer.drift_wheelie": "Drift (Kart) / Wheelie-Kupplung (Pitbike)",
        "key.miniracer.open_config": "Fahrzeug-Konfigurator oeffnen",
        "key.miniracer.horn_starter": "Anlasser / Hupe",
    }
    en = {
        "itemGroup.miniracer": "MiniRacer Motorsport",
        "entity.miniracer.kart": "Racing Kart",
        "entity.miniracer.pitbike": "Pitbike",
        "key.category.miniracer.controls": "MiniRacer Controls",
        "key.miniracer.shift_up": "Shift Up",
        "key.miniracer.shift_down": "Shift Down",
        "key.miniracer.toggle_autoshift": "Toggle Auto/Manual Shift",
        "key.miniracer.drift_wheelie": "Drift (Kart) / Wheelie Clutch (Pitbike)",
        "key.miniracer.open_config": "Open Vehicle Configurator",
        "key.miniracer.horn_starter": "Starter / Horn",
    }

    for k, (_, _, d_name, e_name) in standalone_items.items():
        de[f"item.miniracer.{k}"] = d_name
        en[f"item.miniracer.{k}"] = e_name
    for k, (_, _, d_name, e_name) in ALL_PART_IDS.items():
        de[f"item.miniracer.{k}"] = d_name
        en[f"item.miniracer.{k}"] = e_name
    for k, (d_name, e_name) in BLOCK_NAMES.items():
        de[f"block.miniracer.{k}"] = d_name
        en[f"block.miniracer.{k}"] = e_name

    (ASSETS / "lang" / "de_de.json").write_text(json.dumps(de, indent=2, ensure_ascii=False), encoding="utf-8")
    (ASSETS / "lang" / "en_us.json").write_text(json.dumps(en, indent=2, ensure_ascii=False), encoding="utf-8")


def write_recipe(name: str, pattern: list[str], key: dict[str, str], result_id: str, count: int = 1):
    (DATA / "recipe" / f"{name}.json").write_text(json.dumps({
        "type": "minecraft:crafting_shaped",
        "pattern": pattern,
        "key": key,
        "result": {"id": result_id, "count": count}
    }, indent=2), encoding="utf-8")


def generate_recipes():
    # Core Tools, Handbook & Direct Starter Vehicles
    write_recipe("handbook", [" B ", " I "],
                 {"B": "minecraft:book", "I": "minecraft:iron_ingot"},
                 "miniracer:handbook", 1)
    write_recipe("kart", ["RIR", "IEI", "C C"],
                 {"R": "minecraft:red_concrete", "I": "minecraft:iron_ingot", "E": "minecraft:furnace", "C": "minecraft:black_concrete"},
                 "miniracer:kart", 1)
    write_recipe("pitbike", [" O ", "IEI", "C C"],
                 {"O": "minecraft:orange_concrete", "I": "minecraft:iron_ingot", "E": "minecraft:furnace", "C": "minecraft:black_concrete"},
                 "miniracer:pitbike", 1)
    write_recipe("vehicle_workbench", ["III", "RCR", "SSS"],
                 {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "C": "minecraft:crafting_table", "S": "minecraft:smooth_stone"},
                 "miniracer:vehicle_workbench", 1)
    write_recipe("racing_wrench", [" I ", " RI", "I  "],
                 {"I": "minecraft:iron_ingot", "R": "minecraft:red_dye"},
                 "miniracer:racing_wrench", 1)
    write_recipe("indoor_track_tool", ["GGG", "BDB", "III"],
                 {"G": "minecraft:glass", "B": "minecraft:blue_dye", "D": "minecraft:diamond", "I": "minecraft:iron_ingot"},
                 "miniracer:indoor_track_tool", 1)
    write_recipe("outdoor_track_tool", ["GGG", "EDE", "III"],
                 {"G": "minecraft:grass_block", "E": "minecraft:emerald", "D": "minecraft:diamond", "I": "minecraft:iron_ingot"},
                 "miniracer:outdoor_track_tool", 1)

    # Track Blocks
    write_recipe("racing_asphalt", ["GGG", "GCG", "GGG"],
                 {"G": "minecraft:gravel", "C": "minecraft:black_concrete"},
                 "miniracer:racing_asphalt", 8)
    write_recipe("indoor_epoxy_floor", ["QQQ", "QGQ", "QQQ"],
                 {"Q": "minecraft:quartz", "G": "minecraft:gray_concrete"},
                 "miniracer:indoor_epoxy_floor", 8)
    write_recipe("kerb_red_white", ["RWR", "SSS"],
                 {"R": "minecraft:red_concrete", "W": "minecraft:white_concrete", "S": "minecraft:stone"},
                 "miniracer:kerb_red_white", 6)
    write_recipe("kerb_blue_white", ["BWB", "SSS"],
                 {"B": "minecraft:blue_concrete", "W": "minecraft:white_concrete", "S": "minecraft:stone"},
                 "miniracer:kerb_blue_white", 6)
    write_recipe("tire_barrier", ["CCC", "C C", "CCC"],
                 {"C": "minecraft:black_concrete"},
                 "miniracer:tire_barrier", 4)
    write_recipe("start_finish_line", ["BWB", "WBW", "BWB"],
                 {"B": "minecraft:black_concrete", "W": "minecraft:white_concrete"},
                 "miniracer:start_finish_line", 6)
    write_recipe("pit_lane_floor", ["YGY", "GGG", "YGY"],
                 {"Y": "minecraft:yellow_concrete", "G": "minecraft:gray_concrete"},
                 "miniracer:pit_lane_floor", 8)
    write_recipe("dirt_track_surface", ["DDD", "DGD", "DDD"],
                 {"D": "minecraft:dirt", "G": "minecraft:gravel"},
                 "miniracer:dirt_track_surface", 8)
    write_recipe("start_light_gantry", ["III", "RGR", "III"],
                 {"I": "minecraft:iron_ingot", "R": "minecraft:redstone_lamp", "G": "minecraft:glowstone_dust"},
                 "miniracer:start_light_gantry", 2)

    # Starter & Pro Kart / Pitbike Parts Recipes
    write_recipe("kart_chassis_steel_standard", ["I I", "III", "I I"], {"I": "minecraft:iron_ingot"}, "miniracer:kart_chassis_steel_standard")
    write_recipe("kart_chassis_chromoly_light", ["G G", "GCG", "G G"], {"G": "minecraft:gold_ingot", "C": "miniracer:kart_chassis_steel_standard"}, "miniracer:kart_chassis_chromoly_light")
    write_recipe("kart_chassis_carbon_pro", ["D D", "DCD", "D D"], {"D": "minecraft:diamond", "C": "miniracer:kart_chassis_chromoly_light"}, "miniracer:kart_chassis_carbon_pro")
    write_recipe("kart_chassis_drift_spec", ["P P", "PCP", "P P"], {"P": "minecraft:purple_dye", "C": "miniracer:kart_chassis_steel_standard"}, "miniracer:kart_chassis_drift_spec")

    write_recipe("kart_engine_200cc_4t", ["III", "RFR", "III"], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "F": "minecraft:furnace"}, "miniracer:kart_engine_200cc_4t")
    write_recipe("kart_engine_270cc_4t", [" G ", "GEG", " R "], {"G": "minecraft:gold_ingot", "E": "miniracer:kart_engine_200cc_4t", "R": "minecraft:redstone_block"}, "miniracer:kart_engine_270cc_4t")
    write_recipe("kart_engine_125cc_2t_rotax", [" R ", "DED", " B "], {"R": "minecraft:redstone_block", "D": "minecraft:diamond", "E": "miniracer:kart_engine_270cc_4t", "B": "minecraft:blaze_powder"}, "miniracer:kart_engine_125cc_2t_rotax")
    write_recipe("kart_engine_125cc_2t_kz", [" N ", "DED", " R "], {"N": "minecraft:netherite_ingot", "D": "minecraft:diamond", "E": "miniracer:kart_engine_125cc_2t_rotax", "R": "minecraft:blaze_rod"}, "miniracer:kart_engine_125cc_2t_kz")

    write_recipe("kart_tires_slick_hard", [" C ", "CIC", " C "], {"C": "minecraft:black_concrete", "I": "minecraft:iron_nugget"}, "miniracer:kart_tires_slick_hard")
    write_recipe("kart_tires_slick_medium", [" Y ", "YTY", " Y "], {"Y": "minecraft:yellow_dye", "T": "miniracer:kart_tires_slick_hard"}, "miniracer:kart_tires_slick_medium")
    write_recipe("kart_tires_slick_soft", [" R ", "RTR", " R "], {"R": "minecraft:red_dye", "T": "miniracer:kart_tires_slick_medium"}, "miniracer:kart_tires_slick_soft")
    write_recipe("kart_tires_rain_wet", [" B ", "BTB", " B "], {"B": "minecraft:blue_dye", "T": "miniracer:kart_tires_slick_hard"}, "miniracer:kart_tires_rain_wet")
    write_recipe("kart_tires_drift_compound", [" P ", "PTP", " P "], {"P": "minecraft:purple_dye", "T": "miniracer:kart_tires_slick_hard"}, "miniracer:kart_tires_drift_compound")

    write_recipe("kart_brakes_mech_rear", [" I ", "I I", " R "], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone"}, "miniracer:kart_brakes_mech_rear")
    write_recipe("kart_brakes_hyd_vented", [" G ", "GBG", " R "], {"G": "minecraft:gold_ingot", "B": "miniracer:kart_brakes_mech_rear", "R": "minecraft:redstone"}, "miniracer:kart_brakes_hyd_vented")
    write_recipe("kart_brakes_dual_race", [" D ", "DBD", " R "], {"D": "minecraft:diamond", "B": "miniracer:kart_brakes_hyd_vented", "R": "minecraft:redstone_block"}, "miniracer:kart_brakes_dual_race")

    write_recipe("kart_exhaust_stock", ["III", "I  "], {"I": "minecraft:iron_ingot"}, "miniracer:kart_exhaust_stock")
    write_recipe("kart_exhaust_sport", ["G G", " E "], {"G": "minecraft:gold_ingot", "E": "miniracer:kart_exhaust_stock"}, "miniracer:kart_exhaust_sport")
    write_recipe("kart_exhaust_race_expansion", ["D D", " E "], {"D": "minecraft:diamond", "E": "miniracer:kart_exhaust_sport"}, "miniracer:kart_exhaust_race_expansion")

    write_recipe("kart_bodywork_naked", [" R ", "III"], {"R": "minecraft:red_concrete", "I": "minecraft:iron_ingot"}, "miniracer:kart_bodywork_naked")
    write_recipe("kart_bodywork_sidepods", ["RCR", " R "], {"R": "minecraft:red_concrete", "C": "miniracer:kart_bodywork_naked"}, "miniracer:kart_bodywork_sidepods")
    write_recipe("kart_bodywork_pro_aero", ["D D", "DCD"], {"D": "minecraft:diamond", "C": "miniracer:kart_bodywork_sidepods"}, "miniracer:kart_bodywork_pro_aero")

    write_recipe("kart_drivetrain_balanced", [" I ", "ICI", " I "], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot"}, "miniracer:kart_drivetrain_balanced")
    write_recipe("kart_drivetrain_short", ["R R", " D "], {"R": "minecraft:redstone", "D": "miniracer:kart_drivetrain_balanced"}, "miniracer:kart_drivetrain_short")
    write_recipe("kart_drivetrain_long", ["G G", " D "], {"G": "minecraft:gold_ingot", "D": "miniracer:kart_drivetrain_balanced"}, "miniracer:kart_drivetrain_long")
    write_recipe("kart_drivetrain_seq_6speed", ["D D", "GDG"], {"D": "minecraft:diamond", "G": "miniracer:kart_drivetrain_balanced"}, "miniracer:kart_drivetrain_seq_6speed")

    # Pitbike Parts
    write_recipe("pitbike_frame_steel_cradle", ["III", " I ", "I I"], {"I": "minecraft:iron_ingot"}, "miniracer:pitbike_frame_steel_cradle")
    write_recipe("pitbike_frame_alu_twin_spar", [" G ", "GFG", "   "], {"G": "minecraft:gold_ingot", "F": "miniracer:pitbike_frame_steel_cradle"}, "miniracer:pitbike_frame_alu_twin_spar")
    write_recipe("pitbike_frame_cnc_pro_race", [" D ", "DFD", "   "], {"D": "minecraft:diamond", "F": "miniracer:pitbike_frame_alu_twin_spar"}, "miniracer:pitbike_frame_cnc_pro_race")

    write_recipe("pitbike_engine_110cc_4t", [" I ", "IFI", " R "], {"I": "minecraft:iron_ingot", "F": "minecraft:furnace", "R": "minecraft:redstone"}, "miniracer:pitbike_engine_110cc_4t")
    write_recipe("pitbike_engine_125cc_4t", [" C ", "CEC", "   "], {"C": "minecraft:copper_ingot", "E": "miniracer:pitbike_engine_110cc_4t"}, "miniracer:pitbike_engine_125cc_4t")
    write_recipe("pitbike_engine_140cc_4t_oil", [" G ", "GEG", "   "], {"G": "minecraft:gold_ingot", "E": "miniracer:pitbike_engine_125cc_4t"}, "miniracer:pitbike_engine_140cc_4t_oil")
    write_recipe("pitbike_engine_160cc_4t_4v", [" R ", "DED", "   "], {"R": "minecraft:redstone_block", "D": "minecraft:diamond", "E": "miniracer:pitbike_engine_140cc_4t_oil"}, "miniracer:pitbike_engine_160cc_4t_4v")
    write_recipe("pitbike_engine_190cc_4t_race", [" N ", "DED", " B "], {"N": "minecraft:netherite_ingot", "D": "minecraft:diamond", "E": "miniracer:pitbike_engine_160cc_4t_4v", "B": "minecraft:blaze_rod"}, "miniracer:pitbike_engine_190cc_4t_race")
    write_recipe("pitbike_engine_85cc_2t_mx", [" L ", "DED", " B "], {"L": "minecraft:lime_dye", "D": "minecraft:diamond", "E": "miniracer:pitbike_engine_140cc_4t_oil", "B": "minecraft:blaze_powder"}, "miniracer:pitbike_engine_85cc_2t_mx")

    write_recipe("pitbike_tires_dual_sport", [" C ", "C C", " C "], {"C": "minecraft:black_concrete"}, "miniracer:pitbike_tires_dual_sport")
    write_recipe("pitbike_tires_supermoto_slick", [" O ", "OTO", " O "], {"O": "minecraft:orange_dye", "T": "miniracer:pitbike_tires_dual_sport"}, "miniracer:pitbike_tires_supermoto_slick")
    write_recipe("pitbike_tires_mx_knobby", [" B ", "BTB", " B "], {"B": "minecraft:brown_dye", "T": "miniracer:pitbike_tires_dual_sport"}, "miniracer:pitbike_tires_mx_knobby")
    write_recipe("pitbike_tires_rain_supermoto", [" L ", "LTL", " L "], {"L": "minecraft:light_blue_dye", "T": "miniracer:pitbike_tires_dual_sport"}, "miniracer:pitbike_tires_rain_supermoto")

    write_recipe("pitbike_suspension_standard_fork", ["I I", "S S", "I I"], {"I": "minecraft:iron_ingot", "S": "minecraft:slime_ball"}, "miniracer:pitbike_suspension_standard_fork")
    write_recipe("pitbike_suspension_usd_nitro", ["G G", " S ", "   "], {"G": "minecraft:gold_ingot", "S": "miniracer:pitbike_suspension_standard_fork"}, "miniracer:pitbike_suspension_usd_nitro")
    write_recipe("pitbike_suspension_pro_race", ["D D", " S ", "   "], {"D": "minecraft:diamond", "S": "miniracer:pitbike_suspension_usd_nitro"}, "miniracer:pitbike_suspension_pro_race")

    write_recipe("pitbike_brakes_standard_disc", [" I ", "I I"], {"I": "minecraft:iron_ingot"}, "miniracer:pitbike_brakes_standard_disc")
    write_recipe("pitbike_brakes_wave_oversized", [" O ", "OBO"], {"O": "minecraft:gold_ingot", "B": "miniracer:pitbike_brakes_standard_disc"}, "miniracer:pitbike_brakes_wave_oversized")
    write_recipe("pitbike_brakes_radial_race", [" D ", "DBD"], {"D": "minecraft:diamond", "B": "miniracer:pitbike_brakes_wave_oversized"}, "miniracer:pitbike_brakes_radial_race")

    write_recipe("pitbike_exhaust_stock", [" II", "I  "], {"I": "minecraft:iron_ingot"}, "miniracer:pitbike_exhaust_stock")
    write_recipe("pitbike_exhaust_big_bore", [" G ", " E "], {"G": "minecraft:gold_ingot", "E": "miniracer:pitbike_exhaust_stock"}, "miniracer:pitbike_exhaust_big_bore")
    write_recipe("pitbike_exhaust_titanium_race", [" D ", " E "], {"D": "minecraft:diamond", "E": "miniracer:pitbike_exhaust_big_bore"}, "miniracer:pitbike_exhaust_titanium_race")

    write_recipe("pitbike_bodywork_crf50", ["RRR", "I I"], {"R": "minecraft:red_concrete", "I": "minecraft:iron_ingot"}, "miniracer:pitbike_bodywork_crf50")
    write_recipe("pitbike_bodywork_modern_mx", [" L ", "LCL"], {"L": "minecraft:lime_concrete", "C": "miniracer:pitbike_bodywork_crf50"}, "miniracer:pitbike_bodywork_modern_mx")
    write_recipe("pitbike_bodywork_supermoto_kit", [" O ", "OCO"], {"O": "minecraft:orange_concrete", "C": "miniracer:pitbike_bodywork_crf50"}, "miniracer:pitbike_bodywork_supermoto_kit")


def main():
    ensure_dirs()
    generate_sounds()
    generate_entity_and_icon_textures()
    generate_block_textures_and_models()
    generate_items_and_jsons()
    generate_recipes()
    print("Generated all MiniRacer sounds, textures, models, blockstates, lang, loot tables, and recipes!")


if __name__ == "__main__":
    main()
