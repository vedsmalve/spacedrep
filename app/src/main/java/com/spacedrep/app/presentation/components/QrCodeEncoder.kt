package com.spacedrep.app.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight, zero-dependency QR code matrix generator and Compose Canvas renderer.
 * Produces clean, scannable QR codes for UPI payment URIs.
 */
object QrCodeEncoder {

    // GF(256) arithmetic for Reed-Solomon encoding
    private val expTable = IntArray(512)
    private val logTable = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            expTable[i] = x
            expTable[i + 255] = x
            logTable[x] = i
            x = (x shl 1) xor (if (x and 0x80 != 0) 0x11D else 0)
        }
    }

    private fun gfMultiply(x: Int, y: Int): Int {
        if (x == 0 || y == 0) return 0
        return expTable[logTable[x] + logTable[y]]
    }

    private fun rsComputeRemainder(data: ByteArray, ecCount: Int): ByteArray {
        // Generator polynomial for ecCount
        var gen = intArrayOf(1)
        for (i in 0 until ecCount) {
            val factor = expTable[i]
            val nextGen = IntArray(gen.size + 1)
            for (j in gen.indices) {
                nextGen[j] = nextGen[j] xor gfMultiply(gen[j], factor)
                nextGen[j + 1] = nextGen[j + 1] xor gen[j]
            }
            gen = nextGen
        }

        val res = IntArray(ecCount)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor res[0]
            System.arraycopy(res, 1, res, 0, ecCount - 1)
            res[ecCount - 1] = 0
            for (j in 0 until ecCount) {
                res[j] = res[j] xor gfMultiply(gen[ecCount - 1 - j], factor)
            }
        }
        return ByteArray(ecCount) { res[it].toByte() }
    }

    // Supported QR Version capacities for Byte mode, Error Correction Level M
    // Version 4: 33x33, total bytes 100, data 64, ec 36 (2 blocks of 18)
    // Version 5: 37x37, total bytes 134, data 86, ec 48 (2 blocks of 24)
    // Version 6: 41x41, total bytes 172, data 108, ec 64 (4 blocks of 16)
    data class QrVersionConfig(
        val version: Int,
        val size: Int,
        val totalCodewords: Int,
        val dataCodewords: Int,
        val ecBlocks: Int,
        val ecCodewordsPerBlock: Int,
        val alignmentPositions: IntArray
    )

    private val VERSIONS = listOf(
        QrVersionConfig(3, 29, 70, 44, 2, 13, intArrayOf(6, 22)),
        QrVersionConfig(4, 33, 100, 64, 2, 18, intArrayOf(6, 26)),
        QrVersionConfig(5, 37, 134, 86, 2, 24, intArrayOf(6, 30)),
        QrVersionConfig(6, 41, 172, 108, 4, 16, intArrayOf(6, 34))
    )

    fun encode(text: String): Array<BooleanArray> {
        val rawBytes = text.toByteArray(Charsets.ISO_8859_1)
        val config = VERSIONS.firstOrNull { it.dataCodewords - 3 >= rawBytes.size }
            ?: VERSIONS.last()

        val dataCap = config.dataCodewords
        // Mode indicator for 8-bit byte = 0100 (4 bits)
        // Character count indicator for V1-9 = 8 bits
        val bitBuffer = mutableListOf<Int>()
        fun putBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bitBuffer.add((value shr i) and 1)
            }
        }

        putBits(0b0100, 4)
        putBits(rawBytes.size, 8)
        for (b in rawBytes) {
            putBits(b.toInt() and 0xFF, 8)
        }

        // Terminator (up to 4 zeroes)
        val termBits = minOf(4, dataCap * 8 - bitBuffer.size)
        putBits(0, termBits)

        // Pad to byte boundary
        while (bitBuffer.size % 8 != 0) {
            bitBuffer.add(0)
        }

        // Pad bytes (0xEC, 0x11)
        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bitBuffer.size < dataCap * 8) {
            putBits(padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataBytes = ByteArray(dataCap)
        for (i in 0 until dataCap) {
            var b = 0
            for (j in 0 until 8) {
                b = (b shl 1) or bitBuffer[i * 8 + j]
            }
            dataBytes[i] = b.toByte()
        }

        // Block interleave with Reed-Solomon EC
        val blocks = config.ecBlocks
        val ecPerBlock = config.ecCodewordsPerBlock
        val dataPerBlock = dataCap / blocks
        val dataBlocks = Array(blocks) { b ->
            ByteArray(dataPerBlock) { i -> dataBytes[b * dataPerBlock + i] }
        }
        val ecBlocks = Array(blocks) { b ->
            rsComputeRemainder(dataBlocks[b], ecPerBlock)
        }

        val finalCodewords = mutableListOf<Byte>()
        for (i in 0 until dataPerBlock) {
            for (b in 0 until blocks) {
                finalCodewords.add(dataBlocks[b][i])
            }
        }
        for (i in 0 until ecPerBlock) {
            for (b in 0 until blocks) {
                finalCodewords.add(ecBlocks[b][i])
            }
        }

        val n = config.size
        val matrix = Array(n) { BooleanArray(n) }
        val reserved = Array(n) { BooleanArray(n) }

        fun markReserved(r: Int, c: Int, v: Boolean) {
            if (r in 0 until n && c in 0 until n) {
                matrix[r][c] = v
                reserved[r][c] = true
            }
        }

        // 1. Finder patterns at (0,0), (0, n-7), (n-7, 0)
        fun placeFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val row = top + r
                    val col = left + c
                    if (row in 0 until n && col in 0 until n) {
                        val isBlack = (r in 0..6 && (c == 0 || c == 6)) ||
                                (c in 0..6 && (r == 0 || r == 6)) ||
                                (r in 2..4 && c in 2..4)
                        markReserved(row, col, isBlack)
                    }
                }
            }
        }
        placeFinder(0, 0)
        placeFinder(0, n - 7)
        placeFinder(n - 7, 0)

        // 2. Alignment patterns
        val aligns = config.alignmentPositions
        for (r in aligns) {
            for (c in aligns) {
                if (reserved[r][c]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val isBlack = dr == -2 || dr == 2 || dc == -2 || dc == 2 || (dr == 0 && dc == 0)
                        markReserved(r + dr, c + dc, isBlack)
                    }
                }
            }
        }

        // 3. Timing patterns
        for (i in 8 until n - 8) {
            if (!reserved[6][i]) markReserved(6, i, i % 2 == 0)
            if (!reserved[i][6]) markReserved(i, 6, i % 2 == 0)
        }
        // Dark module
        markReserved(4 * config.version + 9, 8, true)

        // 4. Reserve Format information areas
        for (i in 0..8) {
            if (i in 0 until n) {
                reserved[8][i] = true
                reserved[i][8] = true
            }
        }
        for (i in 0..7) {
            if (n - 1 - i in 0 until n) {
                reserved[8][n - 1 - i] = true
                reserved[n - 1 - i][8] = true
            }
        }

        // 5. Data placement (zigzag right to left, 2 columns at a time)
        var bitIndex = 0
        val totalBits = finalCodewords.size * 8
        var upward = true
        var col = n - 1
        while (col > 0) {
            if (col == 6) col-- // Skip vertical timing column
            val rows = if (upward) (n - 1 downTo 0) else (0 until n)
            for (row in rows) {
                for (c in 0..1) {
                    val currCol = col - c
                    if (!reserved[row][currCol]) {
                        var bit = false
                        if (bitIndex < totalBits) {
                            val byteIdx = bitIndex / 8
                            val bitOff = 7 - (bitIndex % 8)
                            bit = ((finalCodewords[byteIdx].toInt() shr bitOff) and 1) == 1
                            bitIndex++
                        }
                        // Mask pattern 0: (row + col) % 2 == 0
                        val mask = (row + currCol) % 2 == 0
                        matrix[row][currCol] = bit xor mask
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // 6. Format info for Mask 0, ECC Level M: (0b00000 xor 0b101010000010010 = 0b101010000010010)
        // Pre-computed format bits for EC M, Mask 0: 0x5412 (15 bits)
        val formatBits = 0b101010000010010
        for (i in 0..14) {
            val bit = ((formatBits shr (14 - i)) and 1) == 1
            // Along finder pattern top-left
            when {
                i < 6 -> matrix[8][i] = bit
                i == 6 -> matrix[8][7] = bit
                i == 7 -> matrix[8][8] = bit
                i == 8 -> matrix[7][8] = bit
                else -> matrix[14 - i][8] = bit
            }
            // Along other two finders
            if (i < 8) {
                matrix[n - 1 - i][8] = bit
            } else {
                matrix[8][n - 15 + i] = bit
            }
        }

        return matrix
    }
}

@Composable
fun QrCodeView(
    data: String,
    size: Dp = 180.dp,
    modifier: Modifier = Modifier,
    foregroundColor: Color = Color.Black,
    backgroundColor: Color = Color.White
) {
    val matrix = remember(data) {
        try {
            QrCodeEncoder.encode(data)
        } catch (_: Exception) {
            emptyArray()
        }
    }

    if (matrix.isEmpty()) return

    val numModules = matrix.size

    Box(
        modifier = modifier
            .size(size)
            .background(backgroundColor, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val moduleWidth = this.size.width / numModules
            val moduleHeight = this.size.height / numModules

            for (r in 0 until numModules) {
                for (c in 0 until numModules) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = foregroundColor,
                            topLeft = Offset(c * moduleWidth, r * moduleHeight),
                            size = Size(moduleWidth + 0.5f, moduleHeight + 0.5f)
                        )
                    }
                }
            }
        }
    }
}
