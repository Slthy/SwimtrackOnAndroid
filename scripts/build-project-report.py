#!/usr/bin/env python3
"""Build the project report as a selectable-text PDF with Cairo."""

from pathlib import Path
import cairo
import markdown
from lxml import html

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/executive-summary.md"
PDF = ROOT / "output/pdf/swimtrack-mobile-project-report.pdf"
PAGE_W, PAGE_H = 612, 792
LEFT, RIGHT, TOP, BOTTOM = 57, 57, 74, 60
BODY_W = PAGE_W - LEFT - RIGHT
INK = (0.13, 0.17, 0.21)
BLUE = (0.09, 0.23, 0.32)
MUTED = (0.37, 0.43, 0.48)


def font(ctx, size, bold=False, sans=False):
    ctx.select_font_face("DejaVu Sans" if sans else "DejaVu Serif", cairo.FONT_SLANT_NORMAL,
                         cairo.FONT_WEIGHT_BOLD if bold else cairo.FONT_WEIGHT_NORMAL)
    ctx.set_font_size(size)


def width(ctx, value):
    return ctx.text_extents(value).x_advance


def lines(ctx, value, max_width):
    result, current = [], ""
    for word in value.split():
        candidate = f"{current} {word}" if current else word
        if current and width(ctx, candidate) > max_width:
            result.append(current)
            current = word
        else:
            current = candidate
    if current:
        result.append(current)
    return result


class Layout:
    def __init__(self):
        self.surface = cairo.PDFSurface(str(PDF), PAGE_W, PAGE_H)
        self.ctx = cairo.Context(self.surface)
        self.page = 0
        self.y = TOP

    def new_page(self, cover=False):
        if self.page:
            self.surface.show_page()
        self.page += 1
        self.y = TOP
        if not cover:
            ctx = self.ctx
            ctx.set_source_rgb(*MUTED)
            font(ctx, 8, sans=True)
            header = "SWIMTRACK MOBILE  |  PROJECT 2"
            ctx.move_to((PAGE_W - width(ctx, header)) / 2, 35)
            ctx.show_text(header)
            number = str(self.page)
            ctx.move_to(PAGE_W - RIGHT - width(ctx, number), PAGE_H - 31)
            ctx.show_text(number)

    def ensure(self, height):
        if self.y + height > PAGE_H - BOTTOM:
            self.new_page()

    def draw_text(self, value, size=10.2, leading=15.5, color=INK,
                  bold=False, sans=False, indent=0, after=10):
        ctx = self.ctx
        font(ctx, size, bold=bold, sans=sans)
        wrapped = lines(ctx, value, BODY_W - indent)
        self.ensure(len(wrapped) * leading + after)
        for line in wrapped:
            ctx.set_source_rgb(*color)
            ctx.move_to(LEFT + indent, self.y)
            ctx.show_text(line)
            self.y += leading
        self.y += after

    def heading(self, value):
        self.ensure(46)
        self.y += 7
        self.draw_text(value, size=14, leading=20, color=BLUE, bold=True, after=4)

    def figures(self, element):
        items = element.xpath("./figure")
        if not items:
            return
        max_h = 250
        total_h = max_h + 49
        self.ensure(total_h)
        col_w = BODY_W / len(items)
        for index, figure in enumerate(items):
            image = figure.xpath("./img")[0]
            path = ROOT / "docs" / image.get("src")
            surface = cairo.ImageSurface.create_from_png(str(path))
            iw, ih = surface.get_width(), surface.get_height()
            scale = min((col_w - 30) / iw, max_h / ih)
            dw, dh = iw * scale, ih * scale
            x = LEFT + col_w * index + (col_w - dw) / 2
            y = self.y
            self.ctx.save()
            self.ctx.translate(x, y)
            self.ctx.scale(scale, scale)
            self.ctx.set_source_surface(surface, 0, 0)
            self.ctx.paint()
            self.ctx.restore()
            self.ctx.set_source_rgb(0.86, 0.89, 0.91)
            self.ctx.rectangle(x, y, dw, dh)
            self.ctx.set_line_width(0.6)
            self.ctx.stroke()
            caption = " ".join(figure.xpath("./figcaption")[0].itertext())
            font(self.ctx, 8, sans=True)
            self.ctx.set_source_rgb(*MUTED)
            for j, line in enumerate(lines(self.ctx, caption, col_w - 20)):
                self.ctx.move_to(LEFT + col_w * index + 10, y + max_h + 13 + j * 11)
                self.ctx.show_text(line)
        self.y += total_h + 9

    def cover(self):
        self.new_page(cover=True)
        ctx = self.ctx
        ctx.set_source_rgb(*BLUE)
        font(ctx, 9, bold=True, sans=True)
        kicker = "PROJECT 2  ·  FINAL REPORT"
        ctx.move_to((PAGE_W - width(ctx, kicker)) / 2, 277)
        ctx.show_text(kicker)
        font(ctx, 30, bold=True)
        title = "SwimTrack Mobile"
        ctx.move_to((PAGE_W - width(ctx, title)) / 2, 336)
        ctx.show_text(title)
        ctx.set_source_rgb(*INK)
        font(ctx, 12)
        subtitle = "Executive summary and detailed project report"
        ctx.move_to((PAGE_W - width(ctx, subtitle)) / 2, 367)
        ctx.show_text(subtitle)
        font(ctx, 11)
        for i, line in enumerate(["Alessandro Borsato", "December 8, 2026"]):
            ctx.move_to((PAGE_W - width(ctx, line)) / 2, 472 + i * 22)
            ctx.show_text(line)

    def finish(self):
        self.surface.finish()


def main():
    PDF.parent.mkdir(parents=True, exist_ok=True)
    rendered = markdown.markdown(SOURCE.read_text(), extensions=["extra"])
    tree = html.fragment_fromstring(rendered, create_parent="main")
    doc = Layout()
    doc.cover()
    doc.new_page()
    for element in tree:
        if element.get("class") == "cover":
            continue
        if element.tag == "h2":
            doc.heading(" ".join(element.itertext()).strip())
        elif element.tag == "p":
            doc.draw_text(" ".join(element.itertext()).strip())
        elif element.get("class", "").startswith("figure-grid"):
            doc.figures(element)
    doc.finish()
    print(PDF)


if __name__ == "__main__":
    main()
