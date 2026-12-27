package com.example.engine

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.io.InputStream

/**
 * Local HTTPS asset & WebJar resolver for Arena3DWebView.
 * Serves local app assets and bundled Three.js (MIT) modules under
 * https://appassets.androidplatform.net/ so ES Modules + GLTFLoader
 * work offline without file:// CORS blocks.
 */
object ArenaWebAssetResolver {
  const val APP_ASSETS_HOST = "appassets.androidplatform.net"
  const val THREE_BASE_URL = "https://$APP_ASSETS_HOST/assets/arena/three_poc.html"
  const val STUDIO_PREVIEW_URL = "https://$APP_ASSETS_HOST/assets/arena/studio_preview.html"
  private const val THREE_WEBJAR_PREFIX = "META-INF/resources/webjars/three/0.167.1/"

  fun mimeTypeFor(path: String): String {
    val clean = path.substringBefore('?').substringBefore('#').lowercase()
    return when {
      clean.endsWith(".html") -> "text/html"
      clean.endsWith(".js") || clean.endsWith(".mjs") -> "application/javascript"
      clean.endsWith(".json") || clean.endsWith(".gltf") -> "application/json"
      clean.endsWith(".glb") -> "model/gltf-binary"
      clean.endsWith(".wasm") -> "application/wasm"
      clean.endsWith(".css") -> "text/css"
      clean.endsWith(".webp") -> "image/webp"
      clean.endsWith(".png") -> "image/png"
      clean.endsWith(".jpg") || clean.endsWith(".jpeg") -> "image/jpeg"
      clean.endsWith(".svg") -> "image/svg+xml"
      clean.endsWith(".mp4") -> "video/mp4"
      else -> "application/octet-stream"
    }
  }

  fun isSafeRelativePath(path: String): Boolean {
    if (path.isBlank()) return false
    if (path.contains("..") || path.contains("\\") || path.startsWith("/")) return false
    return true
  }

  fun resolve(context: Context, uri: Uri?): WebResourceResponse? {
    if (uri == null || uri.scheme != "https" || uri.host != APP_ASSETS_HOST) return null
    val rawPath = uri.path?.trimStart('/') ?: return null
    if (!isSafeRelativePath(rawPath)) return null

    val stream: InputStream? =
      when {
        rawPath.startsWith("assets/") -> {
          val assetPath = rawPath.removePrefix("assets/")
          if (!isSafeRelativePath(assetPath)) null
          else runCatching { context.assets.open(assetPath) }.getOrNull()
        }
        rawPath.startsWith("webjars/three/") -> {
          val webjarRel = rawPath.removePrefix("webjars/three/")
          if (!isSafeRelativePath(webjarRel)) null
          else resolveWebJarResource(webjarRel)
        }
        else -> null
      }

    if (stream == null) {
      return WebResourceResponse(
        "text/plain",
        "utf-8",
        404,
        "Not Found",
        mapOf("Access-Control-Allow-Origin" to "*"),
        ByteArrayInputStream("Asset not found: $rawPath".toByteArray()),
      )
    }

    return WebResourceResponse(
      mimeTypeFor(rawPath),
      "utf-8",
      200,
      "OK",
      mapOf(
        "Access-Control-Allow-Origin" to "*",
        "Cache-Control" to "no-cache",
      ),
      stream,
    )
  }

  fun resolveWebJarResource(relativePath: String): InputStream? {
    if (!isSafeRelativePath(relativePath)) return null
    val cl = ArenaWebAssetResolver::class.java.classLoader ?: return null
    return cl.getResourceAsStream(THREE_WEBJAR_PREFIX + relativePath)
  }
}
