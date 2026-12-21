package com.visentastudio.fichat.data.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class OfflineAiCatalogFetcher(private val context: Context) {

    private val cacheFile = File(context.filesDir, CACHE_FILE_NAME)

    fun loadCachedAndCurated(): List<OfflineAiModel> {
        val cached = loadCachedModels()
        return mergeModels(OfflineAiModelCatalog.curatedModels, cached)
    }

    suspend fun fetchFromHuggingFace(): Result<List<OfflineAiModel>> = withContext(Dispatchers.IO) {
        try {
            val listUrl = "https://huggingface.co/api/models?author=litert-community&sort=downloads&direction=-1&limit=60&full=true"
            val jsonStr = httpGetText(listUrl)
            val array = JSONArray(jsonStr)

            val candidateRepos = mutableListOf<Pair<String, List<String>>>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val repoId = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val isPrivate = obj.optBoolean("private", false)
                val gatedVal = obj.opt("gated")
                val isGated = gatedVal != null && gatedVal != JSONObject.NULL && gatedVal != false && gatedVal != "false"
                if (isPrivate || isGated) continue

                val siblings = obj.optJSONArray("siblings") ?: continue
                val matchingFiles = mutableListOf<String>()
                for (j in 0 until siblings.length()) {
                    val fileObj = siblings.optJSONObject(j) ?: continue
                    val fileName = fileObj.optString("rfilename")
                    if (isCompatibleAndroidLiteRtLmFile(fileName)) {
                        matchingFiles.add(fileName)
                    }
                }
                if (matchingFiles.isNotEmpty()) {
                    candidateRepos.add(repoId to matchingFiles)
                }
            }

            // Query /tree/main in bounded batches to obtain exact verified byte sizes
            val discovered = mutableListOf<OfflineAiModel>()
            val chunks = candidateRepos.take(MAX_REPOS_TO_INSPECT).chunked(6)
            for (chunk in chunks) {
                val batchResults = coroutineScope {
                    chunk.map { (repoId, files) ->
                        async {
                            runCatching { buildModelsForRepo(repoId, files) }.getOrDefault(emptyList())
                        }
                    }.awaitAll()
                }
                batchResults.forEach { discovered.addAll(it) }
            }

            val merged = mergeModels(OfflineAiModelCatalog.curatedModels, discovered)
            saveCachedModels(discovered)
            Result.success(merged)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildModelsForRepo(repoId: String, candidateFiles: List<String>): List<OfflineAiModel> {
        val treeUrl = "https://huggingface.co/api/models/$repoId/tree/main"
        val sizeMap = mutableMapOf<String, Long>()
        runCatching {
            val treeJson = httpGetText(treeUrl)
            val treeArr = JSONArray(treeJson)
            for (i in 0 until treeArr.length()) {
                val entry = treeArr.optJSONObject(i) ?: continue
                val path = entry.optString("path")
                val lfsSize = entry.optJSONObject("lfs")?.optLong("size", 0L) ?: 0L
                val directSize = entry.optLong("size", 0L)
                val size = if (lfsSize > 0L) lfsSize else directSize
                if (path.isNotBlank() && size > 0L) {
                    sizeMap[path] = size
                }
            }
        }

        // Prefer compact/balanced mobile files under 4.5 GB; keep up to 2 best distinct files per repo
        val scoredFiles = candidateFiles
            .map { file -> file to (sizeMap[file] ?: 0L) }
            .filter { (_, size) -> size == 0L || size in MIN_MOBILE_BYTES..MAX_MOBILE_BYTES }
            .sortedWith(
                compareBy<Pair<String, Long>>(
                    { file -> if (file.first.contains("int4", ignoreCase = true) || file.first.contains("q4", ignoreCase = true)) 0 else 1 },
                    { file -> if (file.first.contains("q8", ignoreCase = true) || file.first.contains("int8", ignoreCase = true)) 0 else 1 },
                    { (_, size) -> if (size > 0L) size else Long.MAX_VALUE }
                )
            )
            .take(1)

        val shortRepoName = repoId.substringAfter("/").replace("-litert-lm", "", ignoreCase = true)
            .replace("_", " ")
            .replace("-", " ")
            .trim()
        val family = OfflineAiBrandAssets.detectFamily("$repoId $shortRepoName")
        val brand = OfflineAiBrandAssets.forFamily(family)

        return scoredFiles.map { (fileName, sizeBytes) ->
            val tier = when {
                sizeBytes in 1L..850_000_000L -> OfflineAiModelTier.COMPACT
                sizeBytes in 850_000_001L..1_900_000_000L -> OfflineAiModelTier.BALANCED
                else -> OfflineAiModelTier.PRO
            }
            val ramHint = when {
                sizeBytes in 1L..850_000_000L -> "4 GB+ RAM"
                sizeBytes in 850_000_001L..1_900_000_000L -> "6 GB+ RAM"
                sizeBytes in 1_900_000_001L..3_100_000_000L -> "8 GB+ RAM"
                sizeBytes > 3_100_000_000L -> "12 GB+ RAM"
                else -> "6 GB+ RAM"
            }
            val cleanId = "hf_${repoId.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
            val sizeLabel = if (sizeBytes > 0L) OfflineAiModelStorage.formatBytes(sizeBytes) else "LiteRT-LM"
            OfflineAiModel(
                id = cleanId,
                name = prettifyModelName(shortRepoName),
                subtitle = "$repoId • On-device LiteRT-LM",
                fileName = fileName,
                downloadUrl = "https://huggingface.co/$repoId/resolve/main/$fileName",
                expectedSizeBytes = sizeBytes,
                sizeDisplay = sizeLabel,
                ramRequirement = ramHint,
                tier = tier,
                family = family,
                iconUrlLight = brand.iconUrlLight,
                iconUrlDark = brand.iconUrlDark,
                fallbackIconRes = brand.fallbackIconRes,
                repoId = repoId,
                isCurated = false
            )
        }
    }

    private fun isCompatibleAndroidLiteRtLmFile(fileName: String): Boolean {
        if (!fileName.endsWith(".litertlm", ignoreCase = true)) return false
        if (fileName.contains("/")) return false
        val lower = fileName.lowercase()
        val excludedTokens = listOf(
            "-web", "_web", ".web",
            "tensor", "mediatek", "mt69", "mt68",
            "qualcomm", "qnn", "npu", "hexagon",
            "exynos", "samsung", "sm8",
            "apple", "coreml", "macos", "ios",
            "dynamic_wi4b32_afp32" // requires litertlm 0.19+ on GPU
        )
        return excludedTokens.none { lower.contains(it) }
    }

    private fun prettifyModelName(raw: String): String {
        return raw.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { token ->
                when (token.lowercase()) {
                    "it" -> "IT"
                    "ai" -> "AI"
                    "gguf", "litert", "lm" -> token.uppercase()
                    "instruct" -> "Instruct"
                    "coder" -> "Coder"
                    "r1" -> "R1"
                    "distill" -> "Distill"
                    else -> token
                }
            }
    }

    private fun mergeModels(
        curated: List<OfflineAiModel>,
        discovered: List<OfflineAiModel>
    ): List<OfflineAiModel> {
        val seenFiles = mutableSetOf<String>()
        val seenRepos = mutableSetOf<String>()
        val result = mutableListOf<OfflineAiModel>()

        curated.forEach { model ->
            seenFiles.add(model.fileName.lowercase())
            if (model.repoId.isNotBlank()) seenRepos.add(model.repoId.lowercase())
            result.add(model)
        }
        discovered.forEach { model ->
            val fileKey = model.fileName.lowercase()
            val repoKey = model.repoId.lowercase()
            if (!seenFiles.contains(fileKey) && (repoKey.isBlank() || !seenRepos.contains(repoKey))) {
                seenFiles.add(fileKey)
                if (repoKey.isNotBlank()) seenRepos.add(repoKey)
                result.add(model)
            }
        }
        return result
    }

    private fun loadCachedModels(): List<OfflineAiModel> {
        if (!cacheFile.exists()) return emptyList()
        return try {
            val array = JSONArray(cacheFile.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val family = runCatching { OfflineAiModelFamily.valueOf(obj.optString("family")) }
                        .getOrDefault(OfflineAiModelFamily.OTHER)
                    val tier = runCatching { OfflineAiModelTier.valueOf(obj.optString("tier")) }
                        .getOrDefault(OfflineAiModelTier.BALANCED)
                    val brand = OfflineAiBrandAssets.forFamily(family)
                    val fileName = obj.optString("fileName")
                    val downloadUrl = obj.optString("downloadUrl")
                    if (fileName.isBlank() || downloadUrl.isBlank()) continue
                    add(
                        OfflineAiModel(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            subtitle = obj.optString("subtitle"),
                            fileName = fileName,
                            downloadUrl = downloadUrl,
                            expectedSizeBytes = obj.optLong("expectedSizeBytes", 0L),
                            sizeDisplay = obj.optString("sizeDisplay"),
                            ramRequirement = obj.optString("ramRequirement"),
                            tier = tier,
                            family = family,
                            iconUrlLight = brand.iconUrlLight,
                            iconUrlDark = brand.iconUrlDark,
                            fallbackIconRes = brand.fallbackIconRes,
                            repoId = obj.optString("repoId"),
                            isCurated = false
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCachedModels(models: List<OfflineAiModel>) {
        try {
            val array = JSONArray()
            models.forEach { m ->
                array.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("subtitle", m.subtitle)
                        put("fileName", m.fileName)
                        put("downloadUrl", m.downloadUrl)
                        put("expectedSizeBytes", m.expectedSizeBytes)
                        put("sizeDisplay", m.sizeDisplay)
                        put("ramRequirement", m.ramRequirement)
                        put("tier", m.tier.name)
                        put("family", m.family.name)
                        put("repoId", m.repoId)
                    }
                )
            }
            cacheFile.writeText(array.toString())
        } catch (_: Exception) {
            // Non-fatal cache write failure
        }
    }

    private fun httpGetText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "FiChat-Android/1.0")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw java.io.IOException("Hugging Face API returned HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val CACHE_FILE_NAME = "offline_ai_catalog_cache.json"
        private const val MAX_REPOS_TO_INSPECT = 24
        private const val MIN_MOBILE_BYTES = 50L * 1024L * 1024L
        private const val MAX_MOBILE_BYTES = 4_600_000_000L
    }
}
