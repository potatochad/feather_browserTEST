package com.example.privacy

import com.example.browser.FingerprintPreset
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.string.*


object WebScripts{

    fun generateInjectionScript(
        preset: FingerprintPreset,
        customUserAgent: Str? = null,
        enableCanvasNoise: Bool = yes,
        fingerprintSeed: Long = 0x5A17C9E3B24D81F7L,
        enableWebRtcProtection: Bool = yes,
        spoofNavigatorIdentity: Bool = preset != FingerprintPreset.DEFAULT || !customUserAgent.isNullOrBlank()
    ): String {
        val platform = preset.platform
        val vendor = preset.vendor
        val cores = preset.hardwareConcurrency
        val memory = preset.deviceMemory
        val isMobile = preset.isMobile
        val uaPlatform = when {
            platform.has("Win") -> "Windows"
            platform.has("Mac") -> "macOS"
            platform.has("Linux x86_64") -> "Linux"
            platform.has("Chrome") -> "Chrome OS"
            else -> "Android"
        }

        val effectiveSeed = if (fingerprintSeed != 0L) fingerprintSeed else 0x5A17C9E3B24D81F7L
        val seedLo = (effectiveSeed and 0x7FFFFFFFL).toInt()
        val seedHi = ((effectiveSeed ushr 32) and 0x7FFFFFFFL).toInt()
        val gpuVariantIdx = ((effectiveSeed ushr 8).toInt() and 0x7FFFFFFF)

        val (webglVendor, webglRenderer) = when (preset) {
            FingerprintPreset.WINDOWS_DESKTOP -> {
                val options = arrayOf(
                    "Google Inc. (NVIDIA)" to "ANGLE (NVIDIA, NVIDIA GeForce RTX 3060 Direct3D11 vs_5_0 ps_5_0, D3D11)",
                    "Google Inc. (Intel)" to "ANGLE (Intel, Intel(R) Iris(R) Xe Graphics Direct3D11 vs_5_0 ps_5_0, D3D11)",
                    "Google Inc. (AMD)" to "ANGLE (AMD, AMD Radeon RX 6600 XT Direct3D11 vs_5_0 ps_5_0, D3D11)"
                )
                options[gpuVariantIdx % options.size]
            }
            FingerprintPreset.ANONYMOUS_STEALTH -> {
                "ARM" to "Mali-G715 MC7"
            }
            FingerprintPreset.DEFAULT -> {
                val options = arrayOf(
                    "Qualcomm" to "Adreno (TM) 740",
                    "Qualcomm" to "Adreno (TM) 730",
                    "ARM" to "Mali-G710 MC10",
                    "ARM" to "Mali-G610 MC6"
                )
                options[gpuVariantIdx % options.size]
            }
        }

        val presetKey = buildString {
            append(preset.name)
            append('_')
            append(Integer.toHexString(customUserAgent.orEmpty().hashCode()))
            append('_')
            append(java.lang.Long.toHexString(effectiveSeed))
            append('_')
            append(if (enableWebRtcProtection) '1' else '0')
            append('_')
            append(if (spoofNavigatorIdentity) '1' else '0')
        }

        return """
        (function() {
            try {
                // Re-injecting the same identity is a no-op; switching profiles applies the
                // new identity immediately without stacking duplicate property descriptors.
                if (window.__feather_fp_key === '$presetKey') return;
                window.__feather_fp_key = '$presetKey';

                const shouldSpoofNav = $spoofNavigatorIdentity;
                const enableNoise = $enableCanvasNoise;
                const protectWebRtc = $enableWebRtcProtection;
                const seedLo = $seedLo;
                const seedHi = $seedHi;
                const targetPlatform = '$platform';
                const targetVendor = '$vendor';
                const targetCores = $cores;
                const targetMemory = $memory;
                const targetMobile = $isMobile;
                const targetUaPlatform = '$uaPlatform';
                const targetWebglVendor = '$webglVendor';
                const targetWebglRenderer = '$webglRenderer';

                // Derive a fast deterministic 32-bit origin-mixed PRNG state (xorshift32)
                let originHash = (seedLo ^ seedHi) | 0;
                try {
                    const host = (window.location && window.location.hostname) ? window.location.hostname : 'feather.local';
                    for (let i = 0; i < host.length; i++) {
                        originHash = Math.imul(originHash ^ host.charCodeAt(i), 0x01000193) | 0;
                    }
                } catch(e) {}
                if (originHash === 0) originHash = 0x6D2B79F5;

                function nextPrng(state) {
                    let x = state | 0;
                    x ^= x << 13;
                    x ^= x >>> 17;
                    x ^= x << 5;
                    return x | 0;
                }

                // 1. Navigator & Client-Hints overrides (when preset or custom UA is active)
                if (shouldSpoofNav && typeof Navigator !== 'undefined' && Navigator.prototype) {
                    try {
                        Object.defineProperty(Navigator.prototype, 'platform', {
                            get: function() { return targetPlatform; },
                            configurable: true,
                            enumerable: true
                        });
                    } catch(e) {}

                    try {
                        Object.defineProperty(Navigator.prototype, 'vendor', {
                            get: function() { return targetVendor; },
                            configurable: true,
                            enumerable: true
                        });
                    } catch(e) {}

                    try {
                        Object.defineProperty(Navigator.prototype, 'hardwareConcurrency', {
                            get: function() { return targetCores; },
                            configurable: true,
                            enumerable: true
                        });
                    } catch(e) {}

                    if ('deviceMemory' in Navigator.prototype) {
                        try {
                            Object.defineProperty(Navigator.prototype, 'deviceMemory', {
                                get: function() { return targetMemory; },
                                configurable: true,
                                enumerable: true
                            });
                        } catch(e) {}
                    }

                    // Client Hints synchronization (Crucial for modern Chromium sites)
                    if (navigator.userAgentData) {
                        try {
                            const origUAD = navigator.userAgentData;
                            const spoofedUAD = {
                                brands: origUAD.brands || [
                                    { brand: 'Chromium', version: '131' },
                                    { brand: 'Google Chrome', version: '131' },
                                    { brand: 'Not_A Brand', version: '24' }
                                ],
                                mobile: targetMobile,
                                platform: targetUaPlatform,
                                getHighEntropyValues: function(hints) {
                                    return origUAD.getHighEntropyValues ? origUAD.getHighEntropyValues(hints).then(function(values) {
                                        return Object.assign({}, values, {
                                            platform: targetUaPlatform,
                                            mobile: targetMobile
                                        });
                                    }) : Promise.resolve({
                                        platform: targetUaPlatform,
                                        mobile: targetMobile
                                    });
                                },
                                toJSON: function() {
                                    return {
                                        brands: this.brands,
                                        mobile: this.mobile,
                                        platform: this.platform
                                    };
                                }
                            };
                            Object.defineProperty(Navigator.prototype, 'userAgentData', {
                                get: function() { return spoofedUAD; },
                                configurable: true,
                                enumerable: true
                            });
                        } catch(e) {}
                    }
                }

                // 2. Per-profile seeded Canvas, WebGL, AudioContext & Battery isolation
                if (enableNoise && !window.__feather_hw_shield_installed) {
                    window.__feather_hw_shield_installed = true;

                    // 2a. Canvas 2D deterministic sub-LSB noise (keyed by profileSeed + origin)
                    try {
                        const origGetImageData = CanvasRenderingContext2D.prototype.getImageData;
                        function applyPixelNoise(imgData) {
                            try {
                                const d = imgData.data;
                                const len = d.length;
                                if (len < 16) return;
                                let s = originHash;
                                const stride = Math.max(16, ((len >>> 6) & ~3));
                                for (let i = 0; i < len; i += stride) {
                                    s = nextPrng(s);
                                    const ch = i + (s & 2); // R, G, or B channel
                                    if (ch < len) {
                                        d[ch] = d[ch] ^ 1;
                                    }
                                }
                            } catch(e) {}
                        }

                        CanvasRenderingContext2D.prototype.getImageData = function(sx, sy, sw, sh) {
                            const img = origGetImageData.apply(this, arguments);
                            if (sw > 1 && sh > 1 && sw <= 1024 && sh <= 1024) {
                                applyPixelNoise(img);
                            }
                            return img;
                        };

                        const origToDataURL = HTMLCanvasElement.prototype.toDataURL;
                        HTMLCanvasElement.prototype.toDataURL = function() {
                            try {
                                const w = this.width, h = this.height;
                                if (w > 1 && h > 1 && w <= 1024 && h <= 1024) {
                                    const ctx2d = this.getContext('2d');
                                    if (ctx2d) {
                                        const img = origGetImageData.call(ctx2d, 0, 0, Math.min(w, 64), Math.min(h, 64));
                                        applyPixelNoise(img);
                                        ctx2d.putImageData(img, 0, 0);
                                    }
                                }
                            } catch(e) {}
                            return origToDataURL.apply(this, arguments);
                        };
                    } catch(e) {}

                    // 2b. WebGL & WebGL2 unmasked GPU vendor/renderer per-profile isolation
                    function patchWebGL(proto) {
                        if (!proto || !proto.getParameter) return;
                        try {
                            const origGetParam = proto.getParameter;
                            proto.getParameter = function(param) {
                                // UNMASKED_VENDOR_WEBGL = 0x9245 (37445), UNMASKED_RENDERER_WEBGL = 0x9246 (37446)
                                if (param === 37445) return targetWebglVendor;
                                if (param === 37446) return targetWebglRenderer;
                                return origGetParam.apply(this, arguments);
                            };
                        } catch(e) {}
                    }
                    if (typeof WebGLRenderingContext !== 'undefined') patchWebGL(WebGLRenderingContext.prototype);
                    if (typeof WebGL2RenderingContext !== 'undefined') patchWebGL(WebGL2RenderingContext.prototype);

                    // 2c. AudioContext / AudioBuffer deterministic microscopic sample offset
                    try {
                        if (typeof AudioBuffer !== 'undefined' && AudioBuffer.prototype.getChannelData) {
                            const origGetChannelData = AudioBuffer.prototype.getChannelData;
                            const audioDelta = ((originHash & 0xFF) - 128) * 1e-7;
                            AudioBuffer.prototype.getChannelData = function() {
                                const buf = origGetChannelData.apply(this, arguments);
                                if (buf && !buf.__feather_noised && buf.length > 0 && buf.length <= 65536) {
                                    buf.__feather_noised = true;
                                    for (let i = 0; i < buf.length; i += 64) {
                                        buf[i] = buf[i] + audioDelta;
                                    }
                                }
                                return buf;
                            };
                        }
                    } catch(e) {}

                    // 2d. Neutralize navigator.getBattery() cross-profile correlation vector
                    try {
                        if (typeof Navigator !== 'undefined' && Navigator.prototype && 'getBattery' in Navigator.prototype) {
                            Navigator.prototype.getBattery = function() {
                                return Promise.resolve({
                                    charging: true,
                                    chargingTime: 0,
                                    dischargingTime: Infinity,
                                    level: 1.0,
                                    onchargingchange: null,
                                    onchargingtimechange: null,
                                    ondischargingtimechange: null,
                                    onlevelchange: null,
                                    addEventListener: function() {},
                                    removeEventListener: function() {},
                                    dispatchEvent: function() { return true; }
                                });
                            };
                        }
                    } catch(e) {}
                }

                // 3. WebRTC Local/STUN IP Leak Guard
                if (protectWebRtc && !window.__feather_webrtc_guarded) {
                    window.__feather_webrtc_guarded = true;
                    try {
                        const OrigPeerConnection = window.RTCPeerConnection || window.webkitRTCPeerConnection;
                        if (OrigPeerConnection) {
                            const WrappedPeerConnection = function(config, constraints) {
                                const safeConfig = Object.assign({}, config || {});
                                // Strip third-party STUN discovery servers when no TURN relay credentials exist
                                if (Array.isArray(safeConfig.iceServers)) {
                                    safeConfig.iceServers = safeConfig.iceServers.filter(function(srv) {
                                        if (!srv || !srv.urls) return false;
                                        const urls = Array.isArray(srv.urls) ? srv.urls : [srv.urls];
                                        return urls.some(function(u) {
                                            return typeof u === 'string' && u.toLowerCase().indexOf('turn:') === 0;
                                        });
                                    });
                                }
                                const pc = new OrigPeerConnection(safeConfig, constraints);
                                return pc;
                            };
                            WrappedPeerConnection.prototype = OrigPeerConnection.prototype;
                            Object.keys(OrigPeerConnection).forEach(function(k) {
                                try { WrappedPeerConnection[k] = OrigPeerConnection[k]; } catch(e) {}
                            });
                            window.RTCPeerConnection = WrappedPeerConnection;
                            if ('webkitRTCPeerConnection' in window) {
                                window.webkitRTCPeerConnection = WrappedPeerConnection;
                            }
                        }
                    } catch(e) {}
                }
            } catch(e) { }
        })();
        """.trimIndent()
    }
}
