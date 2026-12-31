import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

// render <drawable-nodpi dir> <out.gif> <out.apng> <width px> <bg hex RRGGBB>
let a = CommandLine.arguments
func load(_ n: String) -> CGImage {
    let s = CGImageSourceCreateWithURL(URL(fileURLWithPath: a[1] + "/" + n) as CFURL, nil)!
    return CGImageSourceCreateImageAtIndex(s, 0, nil)!
}
let mushaf = load("bookmark_mushaf.png"), mushafSaved = load("bookmark_mushaf_saved.png")
let sheet = load("bookmark_sheet.png"), sheetSaved = load("bookmark_sheet_saved.png")
let W = Int(a[4])!
let bgHex = UInt32(a[5], radix: 16)!
func rgb(_ h: UInt32, _ al: CGFloat = 1) -> CGColor {
    CGColor(srgbRed: CGFloat((h >> 16) & 255) / 255, green: CGFloat((h >> 8) & 255) / 255, blue: CGFloat(h & 255) / 255, alpha: al)
}

// Same numbers as BookmarkHintView.swift › Spec.
let screenW = 402.0, screenH = 438.0, bezel = 17.5, rim = 3.0, radius = 54.0, fadeFrom = 0.86
let canvasW = screenW + bezel * 2, canvasH = screenH + bezel
let sheetTop = 71.0, sheetStart = 480.0, sheetHeight = 400.0, touchD = 56.0, touchFill = 0.24
let verse = CGPoint(x: 80, y: 309), chip = CGPoint(x: 333, y: sheetTop + 177), close = CGPoint(x: 40, y: sheetTop + 41)
let pressAt = 0.8, pressHold = 0.5, sheetUpAt = 1.7, sheetUp = 0.9, chipAt = 3.2, closeAt = 4.8, sheetDown = 0.4
let rest = 5.0, tapDown = 0.5, ring = 0.6, reset = 0.4
let restUntil = closeAt + tapDown + sheetDown + rest
let cycle = restUntil + reset + 0.4

struct Touch { var p: CGPoint; var opacity, scale, pulse, hold: Double; var onPage: Bool }
struct Frame { var saved, sheet, chipSaved: Double; var touch: Touch? }
func ramp(_ t: Double, _ s: Double, _ d: Double) -> Double { min(1, max(0, (t - s) / d)) }
func bezier(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ x: Double) -> Double {
    func v(_ a: Double, _ b: Double, _ s: Double) -> Double { let r = 1 - s; return 3*r*r*s*a + 3*r*s*s*b + s*s*s }
    var lo = 0.0, hi = 1.0
    for _ in 0..<24 { let m = (lo + hi) / 2; if v(x1, x2, m) < x { lo = m } else { hi = m } }
    return v(y1, y2, (lo + hi) / 2)
}
func gesture(_ t: Double, _ start: Double, _ hold: Double, _ p: CGPoint) -> Touch? {
    guard t >= start, t < start + max(0.9 + hold, tapDown + ring) else { return nil }
    let appear = ramp(t, start, 0.25), press = ramp(t, start + 0.35, 0.15)
    let lift = ramp(t, start + tapDown + hold, 0.15), leave = ramp(t, start + 0.65 + hold, 0.25)
    return Touch(p: p, opacity: appear * (1 - leave), scale: 1 - 0.15 * (press - lift), pulse: ramp(t, start + tapDown, ring),
                 hold: hold > 0 ? ramp(t, start + tapDown, hold) * (1 - lift) : 0, onPage: hold > 0)
}
func frame(_ t: Double) -> Frame {
    let up = bezier(0.4, 0, 0.2, 1, ramp(t, sheetUpAt, sheetUp))
    let down = bezier(0.4, 0, 1, 1, ramp(t, closeAt + tapDown, sheetDown))
    let chipSaved = ramp(t, chipAt + tapDown, 0.25)
    let touch = gesture(t, pressAt, pressHold, verse) ?? gesture(t, chipAt, 0, chip) ?? gesture(t, closeAt, 0, close)
    return Frame(saved: chipSaved * (1 - ramp(t, restUntil, reset)), sheet: up * (1 - down), chipSaved: chipSaved, touch: touch)
}

let s = Double(W) / canvasW                 // pixels per screen unit
let H = Int((canvasH * s).rounded())
let pt = Double(W) / 235.0                  // pixels per point at the 235-point size
let space = CGColorSpace(name: CGColorSpace.sRGB)!
let ink: UInt32 = 0x070808, mist: UInt32 = 0xCBCCCD, white: UInt32 = 0xFFFFFF

func draw(_ f: Frame, background: CGColor?) -> CGImage {
    let c = CGContext(data: nil, width: W, height: H, bitsPerComponent: 8, bytesPerRow: 0, space: space, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    c.interpolationQuality = .high
    c.translateBy(x: 0, y: CGFloat(H)); c.scaleBy(x: 1, y: -1)   // top-left origin
    func image(_ img: CGImage, _ y: Double, _ h: Double, _ alpha: Double) {
        guard alpha > 0 else { return }
        c.saveGState(); c.setAlpha(alpha)
        c.translateBy(x: 0, y: (y + h) * s); c.scaleBy(x: 1, y: -1)
        c.draw(img, in: CGRect(x: 0, y: 0, width: screenW * s, height: h * s)); c.restoreGState()
    }
    func touch(_ t: Touch) {
        c.saveGState()
        c.translateBy(x: t.p.x * s, y: t.p.y * s)
        let r = touchD * s / 2
        func circle(_ r: Double) -> CGRect { CGRect(x: -r, y: -r, width: 2*r, height: 2*r) }
        func line(_ r: Double, _ color: UInt32, _ alpha: Double, _ width: Double) {
            c.setStrokeColor(rgb(color, alpha)); c.setLineWidth(width * pt); c.strokeEllipse(in: circle(r))
        }
        // The ring that leaves the finger when it lands.
        if t.pulse > 0, t.pulse < 1 {
            let out = r * (0.85 + 0.95 * bezier(0, 0, 0.2, 1, t.pulse)), fading = 1 - t.pulse
            c.setFillColor(rgb(ink, 0.12 * fading)); c.fillEllipse(in: circle(out))
            line(out, ink, 0.5 * fading, 2)
        }
        c.scaleBy(x: t.scale, y: t.scale)
        c.setFillColor(rgb(ink, touchFill * t.opacity)); c.fillEllipse(in: circle(r))
        line(r, ink, 0.5 * t.opacity, 1)
        line(r - 1.5 * pt, white, 0.9 * t.opacity, 2)
        if t.hold > 0 {
            let ring = r + 4 * pt
            c.setStrokeColor(rgb(ink, t.opacity)); c.setLineWidth(2 * pt); c.setLineCap(.round)
            c.addArc(center: .zero, radius: ring, startAngle: -.pi / 2, endAngle: -.pi / 2 + 2 * .pi * t.hold, clockwise: false)
            c.strokePath()
        }
        c.restoreGState()
    }
    // The phone body, running past the bottom.
    let bodyR = (radius + bezel) * s
    c.addPath(CGPath(roundedRect: CGRect(x: 0, y: 0, width: Double(W), height: Double(H) * 2), cornerWidth: bodyR, cornerHeight: bodyR, transform: nil))
    c.setFillColor(rgb(ink)); c.fillPath()
    let rw = rim * s
    c.addPath(CGPath(roundedRect: CGRect(x: rw/2, y: rw/2, width: Double(W) - rw, height: Double(H) * 2), cornerWidth: bodyR - rw/2, cornerHeight: bodyR - rw/2, transform: nil))
    c.setStrokeColor(rgb(mist)); c.setLineWidth(rw); c.strokePath()
    // The screen.
    c.saveGState()
    c.translateBy(x: bezel * s, y: bezel * s)
    c.addPath(CGPath(roundedRect: CGRect(x: 0, y: 0, width: screenW * s, height: Double(H) * 2), cornerWidth: radius * s, cornerHeight: radius * s, transform: nil))
    c.clip()
    image(mushaf, 0, screenH, 1); image(mushafSaved, 0, screenH, f.saved)
    c.setFillColor(CGColor(srgbRed: 0, green: 0, blue: 0, alpha: 0.5 * f.sheet)); c.fill(CGRect(x: 0, y: 0, width: screenW * s, height: Double(H)))
    if let t = f.touch, t.onPage { touch(t) }
    if f.sheet > 0 {
        let top = sheetStart - (sheetStart - sheetTop) * f.sheet
        image(sheet, top, sheetHeight, 1); image(sheetSaved, top, sheetHeight, f.chipSaved)
    }
    if let t = f.touch, !t.onPage { touch(t) }
    c.restoreGState()
    // The fade at the bottom.
    c.setBlendMode(.destinationIn)
    let g = CGGradient(colorsSpace: space, colors: [CGColor(srgbRed: 0, green: 0, blue: 0, alpha: 1), CGColor(srgbRed: 0, green: 0, blue: 0, alpha: 1), CGColor(srgbRed: 0, green: 0, blue: 0, alpha: 0)] as CFArray, locations: [0, fadeFrom, 1])!
    c.drawLinearGradient(g, start: .zero, end: CGPoint(x: 0, y: Double(H)), options: [])
    if let background {
        c.setBlendMode(.destinationOver); c.setFillColor(background); c.fill(CGRect(x: 0, y: 0, width: W, height: H))
    }
    return c.makeImage()!
}

// Frames at 25 a second; a run of identical frames becomes one long frame.
let fps = 25.0
var times: [(t: Double, dur: Double)] = []
var lastKey = ""
for i in 0..<Int((cycle * fps).rounded()) {
    let t = Double(i) / fps, f = frame(t)
    let key = String(format: "%.4f %.4f %.4f ", f.saved, f.sheet, f.chipSaved) + (f.touch.map { String(format: "%.0f %.0f %.4f %.4f %.4f %.4f", $0.p.x, $0.p.y, $0.opacity, $0.scale, $0.pulse, $0.hold) } ?? "-")
    if key == lastKey { times[times.count - 1].dur += 1 / fps } else { times.append((t, 1 / fps)); lastKey = key }
}
func write(_ path: String, _ type: UTType, background: CGColor?) {
    let d = CGImageDestinationCreateWithURL(URL(fileURLWithPath: path) as CFURL, type.identifier as CFString, times.count, nil)!
    let gif = type == .gif
    CGImageDestinationSetProperties(d, (gif ? [kCGImagePropertyGIFDictionary: [kCGImagePropertyGIFLoopCount: 0]] : [kCGImagePropertyPNGDictionary: [kCGImagePropertyAPNGLoopCount: 0]]) as CFDictionary)
    for (t, dur) in times {
        let props = gif ? [kCGImagePropertyGIFDictionary: [kCGImagePropertyGIFUnclampedDelayTime: dur, kCGImagePropertyGIFDelayTime: dur]] : [kCGImagePropertyPNGDictionary: [kCGImagePropertyAPNGDelayTime: dur]]
        CGImageDestinationAddImage(d, draw(frame(t), background: background), props as CFDictionary)
    }
    print(path, times.count, "frames", W, "x", H, CGImageDestinationFinalize(d))
}
write(a[2], .gif, background: rgb(bgHex))
write(a[3], .png, background: nil)
// A few stills to look at.
for (n, t) in [1.4, 2.2, 3.9, 5.2, 8.0].enumerated() {
    let d = CGImageDestinationCreateWithURL(URL(fileURLWithPath: "still\(n).png") as CFURL, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(d, draw(frame(t), background: rgb(bgHex)), nil); CGImageDestinationFinalize(d)
}
