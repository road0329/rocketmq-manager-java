#!/usr/bin/env python3
"""Generate a rocket app icon for RocketMQ Manager.
Produces multiple PNG sizes and a 512x512 master for .icns conversion.
"""
from PIL import Image, ImageDraw, ImageFilter
import math
import os

OUTPUT_DIR = os.path.join(os.path.dirname(__file__), "src", "main", "resources", "icons")

def create_rocket_icon(size):
    """Draw a professional rocket icon with blue gradient background."""
    # Use 4x supersampling for smooth edges
    SS = 4
    S = size * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    cx, cy = S / 2, S / 2
    radius = S * 0.46  # rounded square "radius" for corner cutting

    # --- Background: rounded square with blue gradient ---
    # Draw gradient by scanning rows
    for y in range(S):
        ratio = y / S
        # Gradient: #1e40af (top) -> #2563eb (middle) -> #3b82f6 (bottom)
        if ratio < 0.5:
            t = ratio * 2
            r = int(30 + (37 - 30) * t)
            g = int(64 + (99 - 64) * t)
            b = int(175 + (235 - 175) * t)
        else:
            t = (ratio - 0.5) * 2
            r = int(37 + (59 - 37) * t)
            g = int(99 + (130 - 99) * t)
            b = int(235 + (246 - 235) * t)
        for x in range(S):
            # Check if inside rounded square
            dx = max(0, abs(x - cx) - (S / 2 - radius))
            dy = max(0, abs(y - cy) - (S / 2 - radius))
            if dx * dx + dy * dy <= radius * radius:
                img.putpixel((x, y), (r, g, b, 255))

    # --- Rocket body (white) ---
    # Rocket dimensions
    rw = S * 0.16    # rocket half-width
    rh = S * 0.32    # rocket half-height (body)
    rcx = cx
    rcy = cy - S * 0.02

    # Rocket nose cone (triangle on top)
    nose_h = S * 0.14
    nose_top = rcy - rh - nose_h
    nose_pts = [
        (rcx, nose_top),                    # top point
        (rcx - rw, rcy - rh),               # bottom-left
        (rcx + rw, rcy - rh),               # bottom-right
    ]
    draw.polygon(nose_pts, fill=(255, 255, 255, 255))

    # Rocket body (rectangle with rounded bottom)
    body_top = rcy - rh
    body_bot = rcy + rh * 0.6
    body_left = rcx - rw
    body_right = rcx + rw
    # Draw body rectangle
    draw.rounded_rectangle(
        [body_left, body_top, body_right, body_bot],
        radius=int(rw * 0.3),
        fill=(255, 255, 255, 255),
    )

    # Rocket window (blue circle)
    win_r = rw * 0.45
    win_cx = rcx
    win_cy = rcy - rh * 0.3
    draw.ellipse(
        [win_cx - win_r, win_cy - win_r, win_cx + win_r, win_cy + win_r],
        fill=(59, 130, 246, 255),  # #3b82f6
    )
    # Window highlight
    hl_r = win_r * 0.35
    draw.ellipse(
        [win_cx - win_r * 0.5 - hl_r, win_cy - win_r * 0.5 - hl_r,
         win_cx - win_r * 0.5 + hl_r, win_cy - win_r * 0.5 + hl_r],
        fill=(147, 197, 253, 200),  # light blue highlight
    )

    # Rocket fins (left and right)
    fin_w = rw * 0.9
    fin_h = rh * 0.7
    fin_top = body_bot - fin_h * 0.3
    fin_bot = body_bot + fin_h * 0.4

    # Left fin
    left_fin = [
        (body_left, fin_top),
        (body_left - fin_w, fin_bot),
        (body_left, fin_bot),
    ]
    draw.polygon(left_fin, fill=(219, 234, 254, 255))  # #dbeafe light

    # Right fin
    right_fin = [
        (body_right, fin_top),
        (body_right + fin_w, fin_bot),
        (body_right, fin_bot),
    ]
    draw.polygon(right_fin, fill=(219, 234, 254, 255))  # #dbeafe light

    # --- Flame (orange/yellow) ---
    flame_w = rw * 0.6
    flame_h = rh * 0.5
    flame_top = body_bot
    flame_bot = flame_top + flame_h

    # Outer flame (orange)
    flame_outer = [
        (rcx - flame_w, flame_top),
        (rcx, flame_bot + flame_h * 0.3),
        (rcx + flame_w, flame_top),
    ]
    draw.polygon(flame_outer, fill=(251, 146, 60, 230))  # orange

    # Inner flame (yellow)
    flame_inner = [
        (rcx - flame_w * 0.5, flame_top),
        (rcx, flame_bot),
        (rcx + flame_w * 0.5, flame_top),
    ]
    draw.polygon(flame_inner, fill=(254, 215, 170, 255))  # light yellow

    # --- Subtle shadow under rocket ---
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shadow_draw = ImageDraw.Draw(shadow)
    shadow_w = rw * 1.5
    shadow_draw.ellipse(
        [rcx - shadow_w, flame_bot + S * 0.02,
         rcx + shadow_w, flame_bot + S * 0.08],
        fill=(0, 0, 0, 30),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=S * 0.01))
    img = Image.alpha_composite(img, shadow)

    # Downsample with high-quality LANCZOS
    img = img.resize((size, size), Image.LANCZOS)
    return img


def main():
    os.makedirs(OUTPUT_DIR, exist_ok=True)

    sizes = [16, 32, 48, 64, 128, 256, 512]
    for s in sizes:
        icon = create_rocket_icon(s)
        path = os.path.join(OUTPUT_DIR, f"rocket-icon-{s}.png")
        icon.save(path, "PNG")
        print(f"Generated: {path} ({s}x{s})")

    # Also save a master 512x512 for icns conversion
    master = create_rocket_icon(512)
    master_path = os.path.join(OUTPUT_DIR, "rocket-icon-512.png")
    master.save(master_path, "PNG")
    print(f"Master icon: {master_path}")

    # Save a plain 256x256 as icon.png (general purpose)
    icon256 = create_rocket_icon(256)
    icon256.save(os.path.join(os.path.dirname(OUTPUT_DIR), "icon.png"), "PNG")
    print("Also saved: src/main/resources/icon.png")


if __name__ == "__main__":
    main()
