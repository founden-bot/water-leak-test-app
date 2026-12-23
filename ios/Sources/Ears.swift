import AVFoundation

/// One second-order filter (the Audio EQ Cookbook's low and high pass, Q 0.707).
private struct Filter {
    private let b0: Double, b1: Double, a1: Double, a2: Double
    private var x1 = 0.0, x2 = 0.0, y1 = 0.0, y2 = 0.0

    init(_ frequency: Double, _ rate: Double, high: Bool) {
        let w = 2 * Double.pi * frequency / rate, alpha = sin(w) / (2 * 0.707), a0 = 1 + alpha
        b1 = (high ? -(1 + cos(w)) : 1 - cos(w)) / a0
        b0 = (high ? (1 + cos(w)) / 2 : (1 - cos(w)) / 2) / a0
        a1 = -2 * cos(w) / a0
        a2 = (1 - alpha) / a0
    }
    mutating func next(_ x: Double) -> Double {
        let y = b0 * x + b1 * x1 + b0 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x; y2 = y1; y1 = y
        return y
    }
}

/// How loud the hiss of water is at the phone's microphone, 300 to 3,000 hertz, about ten times a second, as 0 to 100. It says which of
/// two spots is louder and nothing else. Each buffer is measured and thrown away: no sound is kept or sent.
@MainActor
final class Ears: ObservableObject {
    @Published private(set) var on = false
    @Published private(set) var level = 0.0
    @Published var denied = false
    private var engine: AVAudioEngine?

    func start() {
        AVAudioSession.sharedInstance().requestRecordPermission { yes in
            Task { @MainActor in
                self.denied = !yes
                if yes { self.listen() }
            }
        }
    }

    private func listen() {
        guard !on else { return }
        let session = AVAudioSession.sharedInstance()
        let engine = AVAudioEngine()
        do {
            // Measurement mode leaves the volume alone, or two spots could not be compared; the microphone is the one at the bottom.
            try session.setCategory(.record, mode: .measurement)
            try session.setActive(true)
            if let mic = session.availableInputs?.first(where: { $0.portType == .builtInMic }) {
                try? session.setPreferredInput(mic)
                if let bottom = mic.dataSources?.first(where: { $0.location == .lower }) { try? mic.setPreferredDataSource(bottom) }
            }
            let input = engine.inputNode
            let format = input.outputFormat(forBus: 0)
            guard format.sampleRate > 0, format.channelCount > 0 else { denied = true; return }
            var low = Filter(3000, format.sampleRate, high: false), high = Filter(300, format.sampleRate, high: true)
            input.installTap(onBus: 0, bufferSize: AVAudioFrameCount(format.sampleRate / 10), format: format) { [weak self] buffer, _ in
                guard let sound = buffer.floatChannelData?[0], buffer.frameLength > 0 else { return }
                var sum = 0.0
                for i in 0..<Int(buffer.frameLength) { let v = high.next(low.next(Double(sound[i]))); sum += v * v }
                let heard = Ears.scale((sum / Double(buffer.frameLength)).squareRoot())
                Task { @MainActor in if self?.on == true { self?.level = heard } }
            }
            engine.prepare()
            try engine.start()
            self.engine = engine
            on = true
        } catch {
            denied = true
        }
    }

    func stop() {
        engine?.inputNode.removeTap(onBus: 0)
        engine?.stop()
        engine = nil
        on = false
        level = 0
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    /// -80 decibels of full scale is 0, -10 is 100.
    nonisolated static func scale(_ level: Double) -> Double { min(100, max(0, (20 * log10(max(level, 1e-6)) + 80) / 70 * 100)) }
}
