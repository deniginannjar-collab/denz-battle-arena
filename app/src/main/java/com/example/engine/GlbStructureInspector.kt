package com.example.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.max

data class GlbAnimationInfo(
  val index: Int,
  val name: String,
  val durationSeconds: Double,
  val channelCount: Int,
)

data class GlbMeshPrimitiveInfo(
  val meshIndex: Int,
  val meshName: String,
  val materialName: String,
  val vertices: Int,
  val triangles: Int,
)

data class GlbFileReport(
  val assetPath: String,
  val fileName: String,
  val fileSizeBytes: Long,
  val gltfVersion: String,
  val generator: String,
  val animations: List<GlbAnimationInfo>,
  val skinNames: List<String>,
  val bones: List<String>,
  val meshPrimitives: List<GlbMeshPrimitiveInfo>,
  val totalVertices: Int,
  val totalTriangles: Int,
  val errorMessage: String? = null,
) {
  fun toPlainText(): String {
    val sb = StringBuilder()
    val sizeMb = fileSizeBytes / (1024.0 * 1024.0)
    sb.appendLine("==========================================")
    sb.appendLine("FILE: $fileName")
    sb.appendLine("PATH: assets/$assetPath")
    sb.appendLine("UKURAN: $fileSizeBytes byte (${String.format(Locale.US, "%.2f", sizeMb)} MB)")
    if (errorMessage != null) {
      sb.appendLine("ERROR: $errorMessage")
      sb.appendLine("==========================================")
      return sb.toString()
    }
    sb.appendLine("FORMAT: glTF $gltfVersion | Generator: $generator")
    sb.appendLine()

    sb.appendLine("1. DAFTAR ANIMASI (gltf.animations: ${animations.size})")
    if (animations.isEmpty()) {
      sb.appendLine("   (Tidak ada animasi di dalam file .glb ini)")
    } else {
      animations.forEach { anim ->
        sb.appendLine(
          "   [${anim.index}] ${anim.name} — ${String.format(Locale.US, "%.3f", anim.durationSeconds)} detik (${anim.channelCount} channel)"
        )
      }
    }
    sb.appendLine()

    sb.appendLine("2. DAFTAR BONE / JOINT (${bones.size} tulang${if (skinNames.isNotEmpty()) ", Skin: ${skinNames.joinToString(", ")}" else ""})")
    if (bones.isEmpty()) {
      sb.appendLine("   (Tidak ada bone/joint — model statis)")
    } else {
      bones.forEachIndexed { idx, boneName ->
        sb.appendLine("   [$idx] $boneName")
      }
    }
    sb.appendLine()

    sb.appendLine("3. MESH & MATERIAL (${meshPrimitives.size} bagian)")
    if (meshPrimitives.isEmpty()) {
      sb.appendLine("   (Tidak ada mesh)")
    } else {
      meshPrimitives.forEach { part ->
        sb.appendLine(
          "   - Mesh: ${part.meshName} | Material: ${part.materialName} | Vertex: ${part.vertices} | Triangles: ${part.triangles}"
        )
      }
    }
    sb.appendLine()

    sb.appendLine("4. TOTAL GEOMETRI")
    sb.appendLine("   Total Vertex   : $totalVertices")
    sb.appendLine("   Total Triangles: $totalTriangles")
    sb.appendLine("==========================================")
    return sb.toString()
  }
}

object GlbStructureInspector {
  private const val GLB_MAGIC = 0x46546C67 // "glTF"
  private const val CHUNK_JSON = 0x4E4F534A // "JSON"
  private const val CHUNK_BIN = 0x004E4942 // "BIN\0"

  fun discoverGlbAssetPaths(context: Context): List<String> {
    val found = mutableListOf<String>()
    collectGlbPathsRecursive(context, "models", found)
    collectGlbPathsRecursive(context, "arena/models", found)
    return found.distinct().sorted()
  }

  private fun collectGlbPathsRecursive(context: Context, dir: String, out: MutableList<String>) {
    val entries = runCatching { context.assets.list(dir) }.getOrNull() ?: return
    for (entry in entries) {
      val fullPath = "$dir/$entry"
      if (entry.endsWith(".glb", ignoreCase = true)) {
        out.add(fullPath)
      } else if (!entry.contains('.')) {
        collectGlbPathsRecursive(context, fullPath, out)
      }
    }
  }

  fun inspectAll(context: Context): List<GlbFileReport> {
    val paths = discoverGlbAssetPaths(context)
    return paths.map { path -> inspectAsset(context, path) }
  }

  fun formatCombinedReport(reports: List<GlbFileReport>): String {
    if (reports.isEmpty()) {
      return "Tidak ada file .glb ditemukan di folder assets/models/ atau assets/arena/models/."
    }
    val sb = StringBuilder()
    sb.appendLine("LAPORAN STRUKTUR FILE .GLB — DENZ REALM")
    sb.appendLine("Total File Terdeteksi: ${reports.size}")
    sb.appendLine()
    reports.forEach { report ->
      sb.append(report.toPlainText())
      sb.appendLine()
    }
    return sb.toString().trimEnd()
  }

  fun inspectAsset(context: Context, assetPath: String): GlbFileReport {
    val fileName = assetPath.substringAfterLast('/')
    return try {
      val bytes = context.assets.open(assetPath).use { readAllBytes(it) }
      parseGlbBytes(assetPath = assetPath, fileName = fileName, bytes = bytes)
    } catch (e: Exception) {
      GlbFileReport(
        assetPath = assetPath,
        fileName = fileName,
        fileSizeBytes = 0L,
        gltfVersion = "-",
        generator = "-",
        animations = emptyList(),
        skinNames = emptyList(),
        bones = emptyList(),
        meshPrimitives = emptyList(),
        totalVertices = 0,
        totalTriangles = 0,
        errorMessage = "Gagal membaca aset: ${e.message ?: e::class.java.simpleName}",
      )
    }
  }

  internal fun parseGlbBytes(assetPath: String, fileName: String, bytes: ByteArray): GlbFileReport {
    if (bytes.size < 20) {
      return errorReport(assetPath, fileName, bytes.size.toLong(), "Ukuran file terlalu kecil (< 20 byte).")
    }

    val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val magic = bb.getInt()
    val version = bb.getInt()
    val declaredLength = bb.getInt()
    if (magic != GLB_MAGIC) {
      return errorReport(assetPath, fileName, bytes.size.toLong(), "Header bukan glTF binary (magic=0x${magic.toUInt().toString(16)}).")
    }
    if (declaredLength > bytes.size) {
      return errorReport(assetPath, fileName, bytes.size.toLong(), "File terpotong (header=$declaredLength, aktual=${bytes.size}).")
    }

    var jsonText: String? = null
    var binOffset = -1
    var binLength = 0

    while (bb.remaining() >= 8) {
      val chunkLength = bb.getInt()
      val chunkType = bb.getInt()
      if (chunkLength < 0 || chunkLength > bb.remaining()) break
      val payloadPos = bb.position()
      if (chunkType == CHUNK_JSON && jsonText == null) {
        jsonText = String(bytes, payloadPos, chunkLength, Charsets.UTF_8)
      } else if (chunkType == CHUNK_BIN && binOffset < 0) {
        binOffset = payloadPos
        binLength = chunkLength
      }
      bb.position(payloadPos + chunkLength)
    }

    if (jsonText == null) {
      return errorReport(assetPath, fileName, bytes.size.toLong(), "Chunk JSON glTF tidak ditemukan.")
    }

    val root = JSONObject(jsonText)
    val assetObj = root.optJSONObject("asset")
    val gltfVersion = assetObj?.optString("version").orEmpty().ifBlank { version.toString() }
    val generator = assetObj?.optString("generator").orEmpty().ifBlank { "-" }

    val accessors = root.optJSONArray("accessors") ?: JSONArray()
    val bufferViews = root.optJSONArray("bufferViews") ?: JSONArray()
    val nodes = root.optJSONArray("nodes") ?: JSONArray()
    val meshes = root.optJSONArray("meshes") ?: JSONArray()
    val materials = root.optJSONArray("materials") ?: JSONArray()
    val skins = root.optJSONArray("skins") ?: JSONArray()
    val animations = root.optJSONArray("animations") ?: JSONArray()

    // 1. Animations (index, name, duration in seconds)
    val animList = mutableListOf<GlbAnimationInfo>()
    for (i in 0 until animations.length()) {
      val animObj = animations.optJSONObject(i) ?: continue
      val animName = animObj.optString("name").ifBlank { "Anim_$i" }
      val channels = animObj.optJSONArray("channels") ?: JSONArray()
      val samplers = animObj.optJSONArray("samplers") ?: JSONArray()
      var maxDuration = 0.0
      for (sIdx in 0 until samplers.length()) {
        val sampler = samplers.optJSONObject(sIdx) ?: continue
        val inputAccessorIdx = sampler.optInt("input", -1)
        if (inputAccessorIdx in 0 until accessors.length()) {
          val dur = readAccessorMaxTime(accessors.optJSONObject(inputAccessorIdx), bufferViews, bytes, binOffset, binLength)
          maxDuration = max(maxDuration, dur)
        }
      }
      animList.add(
        GlbAnimationInfo(
          index = i,
          name = animName,
          durationSeconds = maxDuration,
          channelCount = channels.length(),
        )
      )
    }

    // 2. Bones / Joints
    val skinNames = mutableListOf<String>()
    val boneNames = mutableListOf<String>()
    for (sIdx in 0 until skins.length()) {
      val skinObj = skins.optJSONObject(sIdx) ?: continue
      skinNames.add(skinObj.optString("name").ifBlank { "Skin_$sIdx" })
      val joints = skinObj.optJSONArray("joints") ?: JSONArray()
      for (j in 0 until joints.length()) {
        val nodeIdx = joints.optInt(j, -1)
        if (nodeIdx in 0 until nodes.length()) {
          val nodeName = nodes.optJSONObject(nodeIdx)?.optString("name").orEmpty().ifBlank { "Node_$nodeIdx" }
          boneNames.add(nodeName)
        }
      }
    }

    // 3 & 4. Mesh names, materials, vertex & triangle counts
    val meshPrimitives = mutableListOf<GlbMeshPrimitiveInfo>()
    var totalVertices = 0
    var totalTriangles = 0

    for (mIdx in 0 until meshes.length()) {
      val meshObj = meshes.optJSONObject(mIdx) ?: continue
      val meshName = meshObj.optString("name").ifBlank { "Mesh_$mIdx" }
      val primitives = meshObj.optJSONArray("primitives") ?: JSONArray()
      for (pIdx in 0 until primitives.length()) {
        val primObj = primitives.optJSONObject(pIdx) ?: continue
        val attrs = primObj.optJSONObject("attributes")
        val posAccessorIdx = attrs?.optInt("POSITION", -1) ?: -1
        val verts =
          if (posAccessorIdx in 0 until accessors.length()) {
            accessors.optJSONObject(posAccessorIdx)?.optInt("count", 0) ?: 0
          } else {
            0
          }

        val mode = primObj.optInt("mode", 4) // 4 = TRIANGLES
        val indexCount =
          if (primObj.has("indices")) {
            val idxAccessorIdx = primObj.optInt("indices", -1)
            if (idxAccessorIdx in 0 until accessors.length()) {
              accessors.optJSONObject(idxAccessorIdx)?.optInt("count", 0) ?: 0
            } else {
              0
            }
          } else {
            verts
          }
        val tris =
          when (mode) {
            4 -> indexCount / 3
            5, 6 -> max(0, indexCount - 2)
            else -> 0
          }

        val matName =
          if (primObj.has("material")) {
            val matIdx = primObj.optInt("material", -1)
            if (matIdx in 0 until materials.length()) {
              materials.optJSONObject(matIdx)?.optString("name").orEmpty().ifBlank { "Material_$matIdx" }
            } else {
              "(Material #$matIdx)"
            }
          } else {
            "(Tanpa Material)"
          }

        val displayMeshName = if (primitives.length() > 1) "$meshName[$pIdx]" else meshName
        meshPrimitives.add(
          GlbMeshPrimitiveInfo(
            meshIndex = mIdx,
            meshName = displayMeshName,
            materialName = matName,
            vertices = verts,
            triangles = tris,
          )
        )
        totalVertices += verts
        totalTriangles += tris
      }
    }

    return GlbFileReport(
      assetPath = assetPath,
      fileName = fileName,
      fileSizeBytes = bytes.size.toLong(),
      gltfVersion = gltfVersion,
      generator = generator,
      animations = animList,
      skinNames = skinNames,
      bones = boneNames,
      meshPrimitives = meshPrimitives,
      totalVertices = totalVertices,
      totalTriangles = totalTriangles,
    )
  }

  private fun readAccessorMaxTime(
    accessor: JSONObject?,
    bufferViews: JSONArray,
    glbBytes: ByteArray,
    binOffset: Int,
    binLength: Int,
  ): Double {
    if (accessor == null) return 0.0
    val maxArr = accessor.optJSONArray("max")
    if (maxArr != null && maxArr.length() > 0) {
      return maxArr.optDouble(0, 0.0)
    }
    if (binOffset < 0 || binLength <= 0) return 0.0
    val bvIdx = accessor.optInt("bufferView", -1)
    if (bvIdx !in 0 until bufferViews.length()) return 0.0
    val bv = bufferViews.optJSONObject(bvIdx) ?: return 0.0
    val bvOffset = bv.optInt("byteOffset", 0)
    val accOffset = accessor.optInt("byteOffset", 0)
    val stride = max(4, bv.optInt("byteStride", 4))
    val count = accessor.optInt("count", 0)
    val componentType = accessor.optInt("componentType", 5126)
    if (componentType != 5126 || count <= 0) return 0.0

    val start = binOffset + bvOffset + accOffset
    var maxVal = 0.0
    for (i in 0 until count) {
      val pos = start + i * stride
      if (pos + 4 > binOffset + binLength || pos + 4 > glbBytes.size) break
      val f = ByteBuffer.wrap(glbBytes, pos, 4).order(ByteOrder.LITTLE_ENDIAN).float.toDouble()
      if (f > maxVal) maxVal = f
    }
    return maxVal
  }

  private fun errorReport(assetPath: String, fileName: String, sizeBytes: Long, msg: String) =
    GlbFileReport(
      assetPath = assetPath,
      fileName = fileName,
      fileSizeBytes = sizeBytes,
      gltfVersion = "-",
      generator = "-",
      animations = emptyList(),
      skinNames = emptyList(),
      bones = emptyList(),
      meshPrimitives = emptyList(),
      totalVertices = 0,
      totalTriangles = 0,
      errorMessage = msg,
    )

  private fun readAllBytes(input: InputStream): ByteArray {
    val buffer = ByteArrayOutputStream()
    val chunk = ByteArray(16 * 1024)
    while (true) {
      val read = input.read(chunk)
      if (read <= 0) break
      buffer.write(chunk, 0, read)
    }
    return buffer.toByteArray()
  }
}
