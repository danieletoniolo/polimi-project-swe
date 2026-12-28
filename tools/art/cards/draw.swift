// draw scenes/x.metal out.png W H [key=value...] : colour, then ink, then paper. Drawn three times larger than it is kept.
// draw scenes/x.metal @list W H [key=value...]    : many of one variant, which is prepared only once. Each line: out.png, then what changes.
import Metal
import MetalPerformanceShaders
import CoreGraphics
import ImageIO
import Foundation
struct Params { var w: UInt32; var h: UInt32; var seed: UInt32; var count: UInt32; var variant: UInt32; var alpha: UInt32; var ss: UInt32; var pad: UInt32
    var line: Float; var glow: Float; var hatch: Float; var u0: Float }
let av = CommandLine.arguments, W = Int(av[3])!, H = Int(av[4])!, SS = 3
var P = Params(w: UInt32(W*SS), h: UInt32(H*SS), seed: 1, count: 0, variant: 0, alpha: 0, ss: UInt32(SS), pad: 0, line: 1, glow: 0.35, hatch: 1, u0: 0)
var items: [SIMD4<Float>] = []
func set(_ kv: String) { let p = kv.split(separator: "=", maxSplits: 1).map(String.init); let v = p[1]
    switch p[0] { case "seed": P.seed = UInt32(v)!; case "variant": P.variant = UInt32(v)!; case "alpha": P.alpha = UInt32(v)!; case "line": P.line = Float(v)!; case "glow": P.glow = Float(v)!; case "hatch": P.hatch = Float(v)!; case "u0": P.u0 = Float(v)!
    case "items": items = v.split(separator: ";").map { let f = $0.split(separator: ",").map { Float($0)! }; return SIMD4(f[0], f[1], f[2], f[3]) }
    default: fatalError(p[0]) } }
av.dropFirst(5).forEach(set)
let dev = MTLCreateSystemDefaultDevice()!, q = dev.makeCommandQueue()!, dir = URL(fileURLWithPath: av[1]).deletingLastPathComponent().deletingLastPathComponent()
func read(_ n: String) -> String { try! String(contentsOf: dir.appendingPathComponent(n), encoding: .utf8) }
let lib: MTLLibrary; let opt = MTLCompileOptions(); opt.mathMode = .fast; opt.preprocessorMacros = ["VARIANT": NSNumber(value: P.variant)] // so the shape itself can change from one card to another
do { lib = try dev.makeLibrary(source: read("common.metal") + "\n#line 1 \"pen\"\n" + read("pen.metal") + "\n#line 1 \"scene\"\n" + String(contentsOfFile: av[1], encoding: .utf8).replacingOccurrences(of: "#include_worlds", with: read("world.metal")).replacingOccurrences(of: "#include_hull", with: read("hull.metal")).replacingOccurrences(of: "#include_truck", with: read("truck.metal")) + "\n#line 1 \"draw\"\n" + read("draw.metal"), options: opt) }
catch { print("\(error)".split(separator: "\n").filter { $0.contains("error") }.prefix(12).joined(separator: "\n")); exit(1) }
var pipes: [String: MTLComputePipelineState] = [:]
func pipe(_ n: String) -> MTLComputePipelineState { if pipes[n] == nil { pipes[n] = try! dev.makeComputePipelineState(function: lib.makeFunction(name: n)!) }; return pipes[n]! }
func tex(_ w: Int, _ h: Int, _ f: MTLPixelFormat, _ shared: Bool = false) -> MTLTexture { let d = MTLTextureDescriptor.texture2DDescriptor(pixelFormat: f, width: w, height: h, mipmapped: false); d.usage = [.shaderRead, .shaderWrite]; d.storageMode = shared ? .shared : .private; return dev.makeTexture(descriptor: d)! }
var ib = dev.makeBuffer(length: 16)!
func run(_ name: String, _ ts: [MTLTexture], _ w: Int, _ h: Int, tile: Int) { let p = pipe(name); var y = 0
    while y < h { var x = 0; while x < w { let cb = q.makeCommandBuffer()!, e = cb.makeComputeCommandEncoder()!; e.setComputePipelineState(p); for (i, t) in ts.enumerated() { e.setTexture(t, index: i) }
        e.setBytes(&P, length: MemoryLayout<Params>.stride, index: 0); e.setBuffer(ib, offset: 0, index: 1); var o = SIMD2<UInt32>(UInt32(x), UInt32(y)); e.setBytes(&o, length: 8, index: 2)
        e.dispatchThreads(MTLSize(width: min(tile, w - x), height: min(tile, h - y), depth: 1), threadsPerThreadgroup: MTLSize(width: 8, height: 8, depth: 1)); e.endEncoding(); cb.commit(); cb.waitUntilCompleted(); if let er = cb.error { print("gpu \(name): \(er)"); exit(1) }; x += tile }; y += tile } }
let w = W*SS, h = H*SS
let col = tex(w, h, .rgba16Float), geo = tex(w, h, .rgba32Float), ids = tex(w, h, .rgba16Float), inked = tex(w, h, .rgba16Float)
let small = tex(W, H, .rgba32Float), bright = tex(W, H, .rgba32Float), glow = tex(W, H, .rgba32Float), wide = tex(W, H, .rgba32Float), out = tex(W, H, .rgba32Float, true)
func picture(_ to: String) {
    let t0 = Date(); P.count = UInt32(items.count); let i = items.isEmpty ? [SIMD4(0,0,0,0)] : items; ib = dev.makeBuffer(bytes: i, length: i.count * 16)!
    run("lay", [col, geo, ids], w, h, tile: 552)
    run("ink", [col, geo, ids, inked], w, h, tile: 1104)
    run("shrink", [inked, small, bright], W, H, tile: 1200)
    for (s, t) in [(5.0, glow), (22.0, wide)] { let cb = q.makeCommandBuffer()!; let b = MPSImageGaussianBlur(device: dev, sigma: Float(s) * Float(W) / 720); b.edgeMode = .clamp; b.encode(commandBuffer: cb, sourceTexture: bright, destinationTexture: t); cb.commit(); cb.waitUntilCompleted() }
    run("paper", [small, glow, wide, out], W, H, tile: 1200)
    var px = [Float](repeating: 0, count: W*H*4); out.getBytes(&px, bytesPerRow: W*16, from: MTLRegionMake2D(0, 0, W, H), mipmapLevel: 0)
    var by = px.map { UInt8(max(0, min(255, $0*255 + 0.5))) }
    let ctx = CGContext(data: &by, width: W, height: H, bitsPerComponent: 8, bytesPerRow: W*4, space: CGColorSpace(name: CGColorSpace.sRGB)!, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    let dst = CGImageDestinationCreateWithURL(URL(fileURLWithPath: to) as CFURL, "public.png" as CFString, 1, nil)!; CGImageDestinationAddImage(dst, ctx.makeImage()!, nil); CGImageDestinationFinalize(dst)
    print(String(format: "%@ %.1f s", to.split(separator: "/").last! as CVarArg, Date().timeIntervalSince(t0)))
}
if av[2].hasPrefix("@") { for line in try! String(contentsOfFile: String(av[2].dropFirst()), encoding: .utf8).split(separator: "\n") { let f = line.split(separator: " ").map(String.init); f.dropFirst().forEach(set); autoreleasepool { picture(f[0]) } } }
else { picture(av[2]) }
