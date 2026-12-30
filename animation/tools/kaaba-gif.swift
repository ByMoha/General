import AppKit
import CoreImage
import ImageIO
import UniformTypeIdentifiers

// kaaba <Assets.xcassets> <out.gif> <width px> <bg hex> [still seconds…]
// Draws the Kaaba animation frame by frame with the numbers of KaabaTawafView.swift › Spec.
let a = CommandLine.arguments
let assets = a[1], W = Int(a[3])!, bgHex = UInt32(a[4], radix: 16)!
let space = CGColorSpace(name: CGColorSpace.sRGB)!
func rgb(_ h: UInt32, _ al: CGFloat = 1) -> CGColor {
    CGColor(srgbRed: CGFloat((h >> 16) & 255) / 255, green: CGFloat((h >> 8) & 255) / 255, blue: CGFloat(h & 255) / 255, alpha: al)
}
func bitmap(_ w: Int, _ h: Int) -> CGContext {
    let c = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8, bytesPerRow: 0, space: space, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    c.interpolationQuality = .high
    return c
}
/// An SVG from the asset catalog, drawn at `px` pixels wide.
func svg(_ name: String, px: Int, aspect: Double = 1) -> CGImage {
    let img = NSImage(contentsOfFile: "\(assets)/\(name).imageset/\(name).svg")!
    let h = Int((Double(px) * aspect).rounded())
    let c = bitmap(px, h)
    NSGraphicsContext.current = NSGraphicsContext(cgContext: c, flipped: false)
    img.draw(in: NSRect(x: 0, y: 0, width: px, height: h))
    NSGraphicsContext.current = nil
    return c.makeImage()!
}

// Spec.
let center = CGPoint(x: 523.386 / 2, y: 264)
let stepDuration = 8.0
func easeOut(_ x: Double) -> Double {
    var t = x
    for _ in 0..<6 {
        let f = 1.74 * t * t - 0.74 * t * t * t - x, d = 3.48 * t - 2.22 * t * t
        if abs(d) < 1e-6 { break }
        t = min(1, max(0, t - f / d))
    }
    return 3 * t * t - 2 * t * t * t
}
let fadeRadius = 127.0, fadeCenter = CGPoint(x: 345.26, y: 216.33)
let kaabaCanvas = CGSize(width: 235.551, height: 236.722), kaabaCenter = CGPoint(x: 257.16, y: 215.60), kaabaDegrees = 89.4
let shadeBlur = 33.84, shadeOpacity = 0.6
struct Ring { let id: Int; let side: Double; let center: CGPoint; let rest: Double; let steps: [Double]
    func degrees(_ progress: Double) -> Double {
        let whole = Int(progress.rounded(.down)), lap = steps.reduce(0, +)
        var turned = Double(whole / steps.count) * lap
        turned += steps.prefix(whole % steps.count).reduce(0, +)
        turned += steps[whole % steps.count] * easeOut(progress - Double(whole))
        return -(rest + turned)
    }
}
let rings = [
    Ring(id: 1, side: 224, center: CGPoint(x: 261.88, y: 265.05), rest: 82.83, steps: [75, 23.15, 51.85]),
    Ring(id: 2, side: 284, center: CGPoint(x: 261.72, y: 265.20), rest: -37.17, steps: [45, 36.85, 8.15]),
    Ring(id: 3, side: 326, center: CGPoint(x: 261.20, y: 264.36), rest: 67.83, steps: [60, 143.15, 83.15]),
    Ring(id: 4, side: 384, center: CGPoint(x: 259.98, y: 264.58), rest: -67.17, steps: [75, 81.85, 6.85]),
    Ring(id: 5, side: 432, center: CGPoint(x: 261.56, y: 264.61), rest: -52.17, steps: [60, 23.15, 83.15]),
    Ring(id: 6, side: 484, center: CGPoint(x: 262.24, y: 265.80), rest: 97.83, steps: [90, 83.15, 6.85]),
    Ring(id: 7, side: 538, center: CGPoint(x: 262.21, y: 264.31), rest: -97.17, steps: [105, 51.85, 53.15]),
]

// The picture is a square of 548 units around the centre, so the outer ring is never cut.
let units = 548.0, s = Double(W) / units
let origin = CGPoint(x: center.x - units / 2, y: center.y - units / 2)
func px(_ p: CGPoint) -> CGPoint { CGPoint(x: (p.x - origin.x) * s, y: (p.y - origin.y) * s) }
func topLeft(_ c: CGContext) { c.translateBy(x: 0, y: CGFloat(W)); c.scaleBy(x: 1, y: -1) }
/// Draws `img` centred on `at` (pixels), `side` pixels wide, turned clockwise by `degrees`.
func place(_ c: CGContext, _ img: CGImage, at: CGPoint, w: Double, h: Double, degrees: Double) {
    c.saveGState()
    c.translateBy(x: at.x, y: at.y); c.rotate(by: degrees * .pi / 180); c.scaleBy(x: 1, y: -1)
    c.draw(img, in: CGRect(x: -w / 2, y: -h / 2, width: w, height: h))
    c.restoreGState()
}

let ringImages = rings.map { svg("TawafNames\($0.id)", px: Int(($0.side * s * 2).rounded())) }

// The Kaaba group never moves: draw it once, in its own unrotated space, with room for the blur.
let pad = 130.0
let kaabaLayer: CGImage = {
    let w = Int(((kaabaCanvas.width + pad * 2) * s).rounded()), h = Int(((kaabaCanvas.height + pad * 2) * s).rounded())
    let shade = bitmap(w, h)
    shade.translateBy(x: 0, y: CGFloat(h)); shade.scaleBy(x: s, y: -s); shade.translateBy(x: pad, y: pad)
    let wedge = CGMutablePath()
    wedge.move(to: CGPoint(x: 67.689, y: 118.968)); wedge.addLine(to: CGPoint(x: 167.862, y: 67.689))
    wedge.addLine(to: CGPoint(x: 167.862, y: 163.39)); wedge.addLine(to: CGPoint(x: 67.689, y: 169.033)); wedge.closeSubpath()
    shade.addPath(wedge); shade.clip()
    let g = CGGradient(colorsSpace: space, colors: [rgb(0x070808, 0), rgb(0x070808)] as CFArray, locations: [0, 1])!
    shade.drawLinearGradient(g, start: CGPoint(x: 105.254, y: 131.49), end: CGPoint(x: 165.775, y: 118.67), options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
    let ci = CIImage(cgImage: shade.makeImage()!)
    let blurred = ci.applyingFilter("CIGaussianBlur", parameters: [kCIInputRadiusKey: shadeBlur * s])
    let blurredCG = CIContext(options: [.workingColorSpace: space]).createCGImage(blurred, from: ci.extent)!
    let c = bitmap(w, h)
    c.setAlpha(shadeOpacity); c.draw(blurredCG, in: CGRect(x: 0, y: 0, width: w, height: h)); c.setAlpha(1)
    let cube = svg("Kaaba", px: Int((kaabaCanvas.width * s * 2).rounded()), aspect: kaabaCanvas.height / kaabaCanvas.width)
    c.draw(cube, in: CGRect(x: pad * s, y: pad * s, width: kaabaCanvas.width * s, height: kaabaCanvas.height * s))
    return c.makeImage()!
}()

func names(_ progress: Double) -> CGImage {
    let c = bitmap(W, W); topLeft(c)
    for (ring, img) in zip(rings, ringImages) {
        place(c, img, at: px(ring.center), w: ring.side * s, h: ring.side * s, degrees: ring.degrees(progress))
    }
    // The names are the mask of one radial gradient, ink → pearl.
    c.setBlendMode(.sourceIn)
    let g = CGGradient(colorsSpace: space, colors: [rgb(0x070808), rgb(0xE5E5E6)] as CFArray, locations: [0, 1])!
    c.drawRadialGradient(g, startCenter: px(fadeCenter), startRadius: 0, endCenter: px(fadeCenter), endRadius: fadeRadius * s, options: [.drawsAfterEndLocation])
    return c.makeImage()!
}
/// `blend` > 0 mixes in the first frame: the join at the end of the loop.
func draw(_ progress: Double, blend: Double = 0) -> CGImage {
    let c = bitmap(W, W)
    c.setFillColor(rgb(bgHex)); c.fill(CGRect(x: 0, y: 0, width: W, height: W))
    c.setAlpha(1 - blend); c.draw(names(progress), in: CGRect(x: 0, y: 0, width: W, height: W))
    if blend > 0 { c.setAlpha(blend); c.draw(names(0), in: CGRect(x: 0, y: 0, width: W, height: W)) }
    c.setAlpha(1); topLeft(c)
    place(c, kaabaLayer, at: px(kaabaCenter), w: (kaabaCanvas.width + pad * 2) * s, h: (kaabaCanvas.height + pad * 2) * s, degrees: kaabaDegrees)
    return c.makeImage()!
}
func png(_ img: CGImage, _ path: String) {
    let d = CGImageDestinationCreateWithURL(URL(fileURLWithPath: path) as CFURL, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(d, img, nil); CGImageDestinationFinalize(d)
}
if a.count > 5 {
    for t in a[5...] { png(draw(Double(t)! / stepDuration), "kaaba-\(t).png") }
    exit(0)
}

// One loop is three steps (24 s), then a short cross-fade back to the first frame.
let fps = 12.5, loop = stepDuration * 3, join = 0.6
var frames: [(progress: Double, blend: Double, dur: Double)] = []
var lastKey = ""
for i in 0..<Int(loop * fps) {
    let p = Double(i) / fps / stepDuration
    // Near the end of a step the rings barely move: frames less than 0.03° apart become one.
    let key = rings.map { String(Int(($0.degrees(p) / 0.03).rounded())) }.joined(separator: ",")
    if key == lastKey { frames[frames.count - 1].dur += 1 / fps } else { frames.append((p, 0, 1 / fps)); lastKey = key }
}
let joinFrames = Int(join * fps)
for i in 1..<joinFrames { frames.append((2.999999, Double(i) / Double(joinFrames), 1 / fps)) }
let d = CGImageDestinationCreateWithURL(URL(fileURLWithPath: a[2]) as CFURL, UTType.gif.identifier as CFString, frames.count, nil)!
CGImageDestinationSetProperties(d, [kCGImagePropertyGIFDictionary: [kCGImagePropertyGIFLoopCount: 0]] as CFDictionary)
for f in frames {
    CGImageDestinationAddImage(d, draw(f.progress, blend: f.blend), [kCGImagePropertyGIFDictionary: [kCGImagePropertyGIFUnclampedDelayTime: f.dur, kCGImagePropertyGIFDelayTime: f.dur]] as CFDictionary)
}
print(a[2], frames.count, "frames", W, CGImageDestinationFinalize(d))
