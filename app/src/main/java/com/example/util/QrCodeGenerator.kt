package com.example.util

import java.net.URLEncoder

/**
 * Pure Kotlin ISO/IEC 18004 Byte-mode QR Code encoder (Error Correction Level M, Versions 1..10).
 * Generates genuinely scannable QR code matrices for dynamic UPI payment URIs without heavy dependencies.
 */
data class QrMatrix(
    val size: Int,
    val modules: BooleanArray,
) {
    fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

object QrCodeGenerator {

    private fun encodeQueryParam(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun buildUpiPaymentUri(
        upiId: String,
        merchantName: String,
        amountInr: Long,
        orderCode: String,
        paymentReference: String,
    ): String {
        val safePa = encodeQueryParam(upiId)
        val safePn = encodeQueryParam(merchantName)
        val safeTn = encodeQueryParam("AMC Canteen $orderCode")
        val safeTr = encodeQueryParam(paymentReference)
        return "upi://pay?pa=$safePa&pn=$safePn&am=${amountInr}.00&cu=INR&tn=$safeTn&tr=$safeTr"
    }

    // Version specs for Error Correction Level M:
    // Triple(totalCodewords, ecCodewordsPerBlock, numBlocks)
    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecPerBlock: Int,
        val blocksGroup1: Int,
        val dataCwGroup1: Int,
        val blocksGroup2: Int,
        val dataCwGroup2: Int,
        val alignmentCoords: IntArray,
    ) {
        val totalDataCodewords: Int
            get() = blocksGroup1 * dataCwGroup1 + blocksGroup2 * dataCwGroup2
    }

    private val VERSION_SPECS = listOf(
        VersionSpec(1, 26, 10, 1, 16, 0, 0, intArrayOf()),
        VersionSpec(2, 44, 16, 1, 28, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 70, 26, 1, 44, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 100, 18, 2, 32, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 134, 24, 2, 43, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 172, 16, 4, 27, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 196, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 242, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42)),
        VersionSpec(9, 292, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46)),
        VersionSpec(10, 346, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50)),
    )

    // Precomputed 15-bit BCH(15,5) format strings for EC Level M (00) + mask 0..7
    private val FORMAT_INFO_M = intArrayOf(
        0x5412, 0x5125, 0x5E7C, 0x5B4B, 0x45F9, 0x40CE, 0x4F97, 0x4AA0
    )

    // Precomputed 18-bit BCH(18,6) version info for versions 7..10
    private val VERSION_INFO = mapOf(
        7 to 0x07C94,
        8 to 0x085BC,
        9 to 0x09A99,
        10 to 0x0A4D3,
    )

    fun encode(content: String): QrMatrix {
        val bytes = content.toByteArray(Charsets.UTF_8)
        val spec = VERSION_SPECS.firstOrNull { s ->
            val countBits = if (s.version <= 9) 8 else 16
            val neededBits = 4 + countBits + bytes.size * 8
            neededBits <= s.totalDataCodewords * 8
        } ?: VERSION_SPECS.last()

        val maxPayloadBytes = (spec.totalDataCodewords * 8 - (if (spec.version <= 9) 12 else 20)) / 8
        val payload = if (bytes.size > maxPayloadBytes) bytes.copyOf(maxPayloadBytes) else bytes

        val dataCodewords = buildDataCodewords(payload, spec)
        val finalCodewords = interleaveBlocks(dataCodewords, spec)
        return buildMatrix(finalCodewords, spec)
    }

    private fun buildDataCodewords(payload: ByteArray, spec: VersionSpec): ByteArray {
        val bits = ArrayList<Int>(spec.totalDataCodewords * 8)
        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        // Mode indicator: Byte mode = 0100
        appendBits(0b0100, 4)
        val countBits = if (spec.version <= 9) 8 else 16
        appendBits(payload.size, countBits)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        val capacityBits = spec.totalDataCodewords * 8
        val terminator = minOf(4, capacityBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val out = ByteArray(spec.totalDataCodewords)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < out.size) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i + b]
            }
            out[byteIdx++] = v.toByte()
            i += 8
        }
        var padToggle = true
        while (byteIdx < out.size) {
            out[byteIdx++] = if (padToggle) 0xEC.toByte() else 0x11.toByte()
            padToggle = !padToggle
        }
        return out
    }

    private fun interleaveBlocks(data: ByteArray, spec: VersionSpec): ByteArray {
        val dataBlocks = mutableListOf<ByteArray>()
        val ecBlocks = mutableListOf<ByteArray>()
        val generator = rsGeneratorPoly(spec.ecPerBlock)
        var offset = 0

        repeat(spec.blocksGroup1) {
            val block = data.copyOfRange(offset, offset + spec.dataCwGroup1)
            offset += spec.dataCwGroup1
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, generator))
        }
        repeat(spec.blocksGroup2) {
            val block = data.copyOfRange(offset, offset + spec.dataCwGroup2)
            offset += spec.dataCwGroup2
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, generator))
        }

        val result = ByteArray(spec.totalCodewords)
        var pos = 0
        val maxDataLen = maxOf(spec.dataCwGroup1, spec.dataCwGroup2)
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) result[pos++] = block[i]
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ec in ecBlocks) {
                result[pos++] = ec[i]
            }
        }
        return result
    }

    private fun gfMultiply(a: Int, b: Int): Int {
        var x = a
        var y = b
        var r = 0
        repeat(8) {
            if ((y and 1) != 0) r = r xor x
            val hi = x and 0x80
            x = (x shl 1) and 0xFF
            if (hi != 0) x = x xor 0x1D
            y = y ushr 1
        }
        return r
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        var root = 1
        repeat(degree) {
            val next = IntArray(poly.size + 1)
            for (i in poly.indices) {
                next[i] = next[i] xor poly[i]
                next[i + 1] = next[i + 1] xor gfMultiply(poly[i], root)
            }
            poly = next
            root = gfMultiply(root, 2)
        }
        return poly
    }

    private fun rsComputeRemainder(data: ByteArray, generator: IntArray): ByteArray {
        val ecLen = generator.size - 1
        val rem = IntArray(ecLen)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            for (i in 0 until ecLen) {
                rem[i] = rem[i] xor gfMultiply(generator[i + 1], factor)
            }
        }
        return ByteArray(ecLen) { rem[it].toByte() }
    }

    private fun buildMatrix(codewords: ByteArray, spec: VersionSpec): QrMatrix {
        val size = 17 + 4 * spec.version
        val modules = BooleanArray(size * size)
        val isFunction = BooleanArray(size * size)

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y * size + x] = dark
                isFunction[y * size + x] = true
            }
        }

        // Finder patterns + separators
        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until size && y in 0 until size) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        val dark = dist != 2 && dist != 4
                        setFunc(x, y, dark)
                    }
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = (i % 2 == 0)
            if (!isFunction[6 * size + i]) setFunc(i, 6, dark)
            if (!isFunction[i * size + 6]) setFunc(6, i, dark)
        }

        // Alignment patterns
        val coords = spec.alignmentCoords
        for (cy in coords) {
            for (cx in coords) {
                val overlapsFinder = (cx < 9 && cy < 9) || (cx > size - 9 && cy < 9) || (cx < 9 && cy > size - 9)
                if (!overlapsFinder) {
                    for (dy in -2..2) {
                        for (dx in -2..2) {
                            val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                            setFunc(cx + dx, cy + dy, dist != 1)
                        }
                    }
                }
            }
        }

        // Dark module
        setFunc(8, size - 8, true)

        // Reserve format info areas
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8 * size + i] = true
                isFunction[i * size + 8] = true
            }
        }
        for (i in size - 8 until size) {
            isFunction[8 * size + i] = true
            isFunction[i * size + 8] = true
        }

        // Version info (versions >= 7)
        VERSION_INFO[spec.version]?.let { bits ->
            for (i in 0 until 18) {
                val dark = ((bits ushr i) and 1) != 0
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunc(a, b, dark)
                setFunc(b, a, dark)
            }
        }

        // Place data bits in zigzag columns
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var right = size - 1
        var upward = true
        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until size) {
                val y = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val x = right - dx
                    if (!isFunction[y * size + x]) {
                        val dark = if (bitIdx < totalBits) {
                            ((codewords[bitIdx ushr 3].toInt() ushr (7 - (bitIdx and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[y * size + x] = dark
                        bitIdx++
                    }
                }
            }
            upward = !upward
            right -= 2
        }

        // Apply Mask 0 ((x + y) % 2 == 0) — standard valid QR mask + exact Format Info M[0]
        val mask = 0
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (!isFunction[y * size + x] && ((x + y) % 2 == 0)) {
                    modules[y * size + x] = !modules[y * size + x]
                }
            }
        }

        // Write format information bits for EC Level M + mask 0
        val formatBits = FORMAT_INFO_M[mask]
        for (i in 0..5) modules[8 * size + i] = ((formatBits ushr (14 - i)) and 1) != 0
        modules[8 * size + 7] = ((formatBits ushr 8) and 1) != 0
        modules[8 * size + 8] = ((formatBits ushr 7) and 1) != 0
        modules[7 * size + 8] = ((formatBits ushr 6) and 1) != 0
        for (i in 9..14) modules[(14 - i) * size + 8] = ((formatBits ushr (14 - i)) and 1) != 0

        for (i in 0..7) modules[(size - 1 - i) * size + 8] = ((formatBits ushr (14 - i)) and 1) != 0
        for (i in 8..14) modules[8 * size + (size - 15 + i)] = ((formatBits ushr (14 - i)) and 1) != 0

        return QrMatrix(size = size, modules = modules)
    }
}
