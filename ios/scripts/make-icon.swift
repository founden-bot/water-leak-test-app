// Draws the App Store icon (1024 px, opaque, full bleed: iOS rounds the corners itself): a white drop under a looking glass, on the brand
// blue of waterdamagerepair.now (#0A78C2). Usage: swift make-icon.swift <out.png> [size]
import CoreGraphics
import Foundation
import ImageIO
import UniformTypeIdentifiers

let size = CommandLine.arguments.count > 2 ? Int(CommandLine.arguments[2])! : 1024
let blue = CGColor(srgbRed: 0x0A / 255, green: 0x78 / 255, blue: 0xC2 / 255, alpha: 1)
let white = CGColor(srgbRed: 1, green: 1, blue: 1, alpha: 1)
let ctx = CGContext(data: nil, width: size, height: size, bitsPerComponent: 8, bytesPerRow: 0, space: CGColorSpace(name: CGColorSpace.sRGB)!,
                    bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
ctx.scaleBy(x: CGFloat(size) / 1024, y: CGFloat(size) / 1024)
ctx.setFillColor(blue)
ctx.fill(CGRect(x: 0, y: 0, width: 1024, height: 1024))

// The glass: a ring with its handle to the lower right, drawn with y up.
let c = CGPoint(x: 462, y: 566), ring: CGFloat = 262
ctx.setStrokeColor(white)
ctx.setLineCap(.round)
ctx.setLineWidth(104)
ctx.move(to: CGPoint(x: c.x + 226, y: c.y - 226))
ctx.addLine(to: CGPoint(x: 838, y: 190))
ctx.strokePath()
ctx.setLineWidth(66)
ctx.strokeEllipse(in: CGRect(x: c.x - ring, y: c.y - ring, width: ring * 2, height: ring * 2))

// The drop in it: a circle with a tip.
let d = CGPoint(x: c.x, y: c.y - 42), r: CGFloat = 104, tip = CGPoint(x: c.x, y: c.y + 158)
let a = acos(r / (tip.y - d.y))
let right = CGPoint(x: d.x + r * sin(a), y: d.y + r * cos(a)), left = CGPoint(x: d.x - r * sin(a), y: right.y)
func toward(_ p: CGPoint, _ k: CGFloat) -> CGPoint { CGPoint(x: p.x + (tip.x - p.x) * k, y: p.y + (tip.y - p.y) * k) }
let drop = CGMutablePath()
drop.move(to: tip)
drop.addCurve(to: left, control1: CGPoint(x: tip.x - 20, y: tip.y - 48), control2: toward(left, 0.42))
drop.addArc(center: d, radius: r, startAngle: .pi / 2 + a, endAngle: .pi / 2 - a + 2 * .pi, clockwise: false)
drop.addCurve(to: tip, control1: toward(right, 0.42), control2: CGPoint(x: tip.x + 20, y: tip.y - 48))
drop.closeSubpath()
ctx.setFillColor(white)
ctx.setLineWidth(16)
ctx.setLineJoin(.round)
ctx.addPath(drop)
ctx.drawPath(using: .fillStroke)

let out = URL(fileURLWithPath: CommandLine.arguments[1])
let dest = CGImageDestinationCreateWithURL(out as CFURL, UTType.png.identifier as CFString, 1, nil)!
CGImageDestinationAddImage(dest, ctx.makeImage()!, nil)
precondition(CGImageDestinationFinalize(dest), "could not write \(out.path)")
print("wrote \(out.path)")
