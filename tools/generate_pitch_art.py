"""Generates the bundled SVG pitch illustrations used by the demo data.

Run: python tools/generate_pitch_art.py
Output: src/main/resources/static/images/pitches/*.svg
"""
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src" / "main" / "resources" / "static" / "images" / "pitches"
W, H = 1200, 800


def stripes(x, y, w, h, n, c1, c2, vertical=True):
    parts = []
    for i in range(n):
        color = c1 if i % 2 == 0 else c2
        if vertical:
            sw = w / n
            parts.append(f'<rect x="{x + i * sw:.1f}" y="{y}" width="{sw + 0.5:.1f}" height="{h}" fill="{color}"/>')
        else:
            sh = h / n
            parts.append(f'<rect x="{x}" y="{y + i * sh:.1f}" width="{w}" height="{sh + 0.5:.1f}" fill="{color}"/>')
    return "".join(parts)


def pitch_lines(x, y, w, h, line="#ffffff", opacity=0.9, sw=5):
    cx, cy = x + w / 2, y + h / 2
    box_w, box_h = w * 0.16, h * 0.55
    six_w, six_h = w * 0.06, h * 0.26
    return f"""
    <g fill="none" stroke="{line}" stroke-width="{sw}" stroke-opacity="{opacity}">
      <rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4"/>
      <line x1="{cx}" y1="{y}" x2="{cx}" y2="{y + h}"/>
      <circle cx="{cx}" cy="{cy}" r="{h * 0.16}"/>
      <rect x="{x}" y="{cy - box_h / 2}" width="{box_w}" height="{box_h}"/>
      <rect x="{x + w - box_w}" y="{cy - box_h / 2}" width="{box_w}" height="{box_h}"/>
      <rect x="{x}" y="{cy - six_h / 2}" width="{six_w}" height="{six_h}"/>
      <rect x="{x + w - six_w}" y="{cy - six_h / 2}" width="{six_w}" height="{six_h}"/>
      <path d="M {x + box_w} {cy - h * 0.12} A {h * 0.14} {h * 0.14} 0 0 1 {x + box_w} {cy + h * 0.12}"/>
      <path d="M {x + w - box_w} {cy - h * 0.12} A {h * 0.14} {h * 0.14} 0 0 0 {x + w - box_w} {cy + h * 0.12}"/>
    </g>
    <circle cx="{cx}" cy="{cy}" r="7" fill="{line}" fill-opacity="{opacity}"/>
    <rect x="{x - 14}" y="{cy - h * 0.07}" width="14" height="{h * 0.14}" fill="none" stroke="{line}" stroke-width="4"/>
    <rect x="{x + w}" y="{cy - h * 0.07}" width="14" height="{h * 0.14}" fill="none" stroke="{line}" stroke-width="4"/>
    """


def floodlights(color="#fff7d6"):
    glows = []
    for (gx, gy) in [(90, 70), (W - 90, 70), (90, H - 70), (W - 90, H - 70)]:
        glows.append(f'<circle cx="{gx}" cy="{gy}" r="260" fill="url(#glow)"/>')
        glows.append(f'<circle cx="{gx}" cy="{gy}" r="10" fill="{color}"/>')
    return "".join(glows)


def frame(defs, body, title, subtitle, accent):
    return f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" role="img" aria-label="{title}">
  <defs>
    <radialGradient id="glow" cx="50%" cy="50%" r="50%">
      <stop offset="0%" stop-color="#fffbe6" stop-opacity="0.55"/>
      <stop offset="100%" stop-color="#fffbe6" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="shade" x1="0" y1="0" x2="0" y2="1">
      <stop offset="55%" stop-color="#000" stop-opacity="0"/>
      <stop offset="100%" stop-color="#000" stop-opacity="0.65"/>
    </linearGradient>
    {defs}
  </defs>
  {body}
  <rect width="{W}" height="{H}" fill="url(#shade)"/>
  <rect x="60" y="{H - 150}" width="8" height="84" rx="4" fill="{accent}"/>
  <text x="88" y="{H - 100}" font-family="Segoe UI, Arial, sans-serif" font-size="54" font-weight="700" fill="#ffffff">{title}</text>
  <text x="90" y="{H - 62}" font-family="Segoe UI, Arial, sans-serif" font-size="26" fill="#e6f4ea" fill-opacity="0.9">{subtitle}</text>
</svg>
"""


def outdoor(name, subtitle, c1, c2, bg, accent, lights=True, n=12):
    px, py, pw, ph = 110, 90, W - 220, H - 230
    body = f'<rect width="{W}" height="{H}" fill="{bg}"/>'
    body += stripes(0, 0, W, H, n + 4, c1, c2)
    body += pitch_lines(px, py, pw, ph)
    if lights:
        body += floodlights()
    return frame("", body, name, subtitle, accent)


def indoor(name, subtitle, accent):
    px, py, pw, ph = 130, 100, W - 260, H - 250
    defs = """<linearGradient id="court" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#1f4e79"/><stop offset="100%" stop-color="#16324f"/></linearGradient>"""
    body = f'<rect width="{W}" height="{H}" fill="#0d1b2a"/>'
    body += f'<rect x="60" y="40" width="{W - 120}" height="{H - 120}" rx="18" fill="#243b55"/>'
    body += f'<rect x="{px - 30}" y="{py - 30}" width="{pw + 60}" height="{ph + 60}" rx="12" fill="url(#court)"/>'
    body += pitch_lines(px, py, pw, ph, line="#f5d76e", opacity=0.95, sw=4)
    for i in range(9):
        body += f'<rect x="{100 + i * 125}" y="18" width="70" height="10" rx="5" fill="#e8f1ff" fill-opacity="0.9"/>'
    return frame(defs, body, name, subtitle, accent)


def ball_detail():
    defs = ""
    body = stripes(0, 0, W, H, 10, "#2f8f46", "#2a8040", vertical=False)
    body += '<ellipse cx="640" cy="560" rx="210" ry="40" fill="#000" fill-opacity="0.25"/>'
    body += '<circle cx="620" cy="380" r="190" fill="#fafafa" stroke="#222" stroke-width="6"/>'
    body += '<polygon points="620,300 690,350 664,430 576,430 550,350" fill="#1b1b1b"/>'
    for (x, y) in [(620, 205), (780, 330), (730, 520), (510, 520), (460, 330)]:
        body += f'<circle cx="{x}" cy="{y}" r="44" fill="#1b1b1b"/>'
    body += '<g stroke="#1b1b1b" stroke-width="6">'
    body += '<line x1="620" y1="300" x2="620" y2="249"/><line x1="690" y1="350" x2="738" y2="334"/>'
    body += '<line x1="664" y1="430" x2="700" y2="486"/><line x1="576" y1="430" x2="540" y2="486"/>'
    body += '<line x1="550" y1="350" x2="502" y2="334"/></g>'
    body += '<circle cx="560" cy="300" r="60" fill="#fff" fill-opacity="0.25"/>'
    return frame(defs, body, "Match-ready equipment", "Balls, bibs and goals available on request", "#f5b700")


def locker_detail():
    body = '<rect width="1200" height="800" fill="#1e2a38"/>'
    for i in range(8):
        x = 70 + i * 135
        body += f'<rect x="{x}" y="90" width="120" height="420" rx="8" fill="#2f4a68" stroke="#4d6f94" stroke-width="3"/>'
        body += f'<rect x="{x + 20}" y="130" width="80" height="10" rx="5" fill="#86a8cf"/>'
        body += f'<rect x="{x + 20}" y="150" width="80" height="10" rx="5" fill="#86a8cf"/>'
        body += f'<circle cx="{x + 96}" cy="320" r="7" fill="#f5b700"/>'
    body += '<rect x="60" y="540" width="1080" height="40" rx="10" fill="#a0703c"/>'
    body += '<rect x="110" y="580" width="20" height="70" fill="#5b3d1f"/><rect x="1070" y="580" width="20" height="70" fill="#5b3d1f"/>'
    return frame("", body, "Changing rooms & showers", "Clean, secure lockers for every team", "#22c55e")


def placeholder():
    return f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">
  {stripes(0, 0, W, H, 12, '#1f7a3a', '#1b6e34')}
  {pitch_lines(110, 90, W - 220, H - 180, opacity=0.6)}
</svg>
"""


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    files = {
        "falcon-arena.svg": outdoor("Falcon Arena", "5-a-side - 3G artificial turf - floodlit", "#1f8a3d", "#1a7a35", "#0f3d1f", "#22c55e"),
        "royal-stadium.svg": outdoor("Royal Stadium", "11-a-side - natural grass - stadium seating", "#2e9e4f", "#278a44", "#0f3d1f", "#f5b700", n=16),
        "eagle-park.svg": outdoor("Eagle Park", "7-a-side - hybrid grass", "#3aa65a", "#32944f", "#123f22", "#38bdf8", lights=False),
        "night-owl-dome.svg": indoor("Night Owl Dome", "5-a-side - indoor court - climate controlled", "#a78bfa"),
        "olive-grove.svg": outdoor("Olive Grove Pitch", "7-a-side - open-air artificial turf", "#4f9a3c", "#468a35", "#1d3b14", "#84cc16", lights=False, n=10),
        "detail-ball.svg": ball_detail(),
        "detail-locker.svg": locker_detail(),
    }
    for name, svg in files.items():
        (OUT / name).write_text(svg, encoding="utf-8")
    (OUT.parent / "pitch-placeholder.svg").write_text(placeholder(), encoding="utf-8")
    hero = outdoor("", "", "#1f8a3d", "#1a7a35", "#0f3d1f", "#22c55e", n=18).replace(
        '<rect x="60" y="650" width="8" height="84" rx="4" fill="#22c55e"/>', "")
    (OUT.parent / "hero-pitch.svg").write_text(hero, encoding="utf-8")
    print(f"Wrote {len(files) + 2} SVG files to {OUT}")


if __name__ == "__main__":
    main()
