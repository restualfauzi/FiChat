package com.visentastudio.fichat.data.ai

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import androidx.annotation.DrawableRes
import com.visentastudio.fichat.R
import java.io.File
import kotlin.math.roundToInt

enum class OfflineAiModelTier {
    COMPACT,
    BALANCED,
    PRO
}

enum class OfflineAiModelCapability {
    FAST,
    LIGHTWEIGHT,
    MULTILINGUAL,
    REASONING,
    CODING,
    FLAGSHIP
}

enum class OfflineAiModelFamily(val displayName: String) {
    QWEN("Qwen"),
    GEMMA("Gemma"),
    DEEPSEEK("DeepSeek"),
    LLAMA("Llama"),
    PHI("Phi"),
    MISTRAL("Mistral"),
    SMOLLM("SmolLM"),
    OTHER("Other")
}

data class OfflineAiBrandIcon(
    val iconUrlLight: String,
    val iconUrlDark: String,
    @DrawableRes val fallbackIconRes: Int
)

object OfflineAiBrandAssets {
    private const val CDN_BASE = "https://cdn.jsdelivr.net/npm/@lobehub/icons-static-png@latest"

    fun forFamily(family: OfflineAiModelFamily): OfflineAiBrandIcon = when (family) {
        OfflineAiModelFamily.QWEN -> OfflineAiBrandIcon(
            iconUrlLight = "$CDN_BASE/light/qwen-color.png",
            iconUrlDark = "$CDN_BASE/dark/qwen-color.png",
            fallbackIconRes = R.drawable.ic_model_qwen
        )
        OfflineAiModelFamily.GEMMA -> OfflineAiBrandIcon(
            iconUrlLight = "$CDN_BASE/light/gemma-color.png",
            iconUrlDark = "$CDN_BASE/dark/gemma-color.png",
            fallbackIconRes = R.drawable.ic_model_gemma
        )
        OfflineAiModelFamily.DEEPSEEK -> OfflineAiBrandIcon(
            iconUrlLight = "$CDN_BASE/light/deepseek-color.png",
            iconUrlDark = "$CDN_BASE/dark/deepseek-color.png",
            fallbackIconRes = R.drawable.ic_model_deepseek
        )
        OfflineAiModelFamily.LLAMA -> OfflineAiBrandIcon(
            iconUrlLight = "$CDN_BASE/light/meta-color.png",
            iconUrlDark = "$CDN_BASE/dark/meta-color.png",
            fallbackIconRes = R.drawable.ic_model_meta
        )
        OfflineAiModelFamily.PHI -> OfflineAiBrandIcon(
            iconUrlLight = "$CDN_BASE/light/microsoft-color.png",
            iconUrlDark = "$CDN_BASE/dark/microsoft-color.png",
            fallbackIconRes = R.drawable.ic_model_phi
        )
        OfflineAiModelFamily.MISTRAL -> OfflineAiBrandIcon(
            iconUrlLight = "$CDN_BASE/light/mistral-color.png",
            iconUrlDark = "$CDN_BASE/dark/mistral-color.png",
            fallbackIconRes = R.drawable.ic_model_mistral
        )
        OfflineAiModelFamily.SMOLLM -> OfflineAiBrandIcon(
            iconUrlLight = "$CDN_BASE/light/huggingface-color.png",
            iconUrlDark = "$CDN_BASE/dark/huggingface-color.png",
            fallbackIconRes = R.drawable.ic_model_huggingface
        )
        OfflineAiModelFamily.OTHER -> OfflineAiBrandIcon(
            iconUrlLight = "$CDN_BASE/light/huggingface-color.png",
            iconUrlDark = "$CDN_BASE/dark/huggingface-color.png",
            fallbackIconRes = R.drawable.ic_model_huggingface
        )
    }

    fun detectFamily(repoOrName: String): OfflineAiModelFamily {
        val lower = repoOrName.lowercase()
        return when {
            lower.contains("qwen") -> OfflineAiModelFamily.QWEN
            lower.contains("gemma") -> OfflineAiModelFamily.GEMMA
            lower.contains("deepseek") -> OfflineAiModelFamily.DEEPSEEK
            lower.contains("llama") -> OfflineAiModelFamily.LLAMA
            lower.contains("phi") -> OfflineAiModelFamily.PHI
            lower.contains("mistral") || lower.contains("ministral") -> OfflineAiModelFamily.MISTRAL
            lower.contains("smollm") || lower.contains("smol") -> OfflineAiModelFamily.SMOLLM
            else -> OfflineAiModelFamily.OTHER
        }
    }

    fun inferCapabilities(model: OfflineAiModel): List<OfflineAiModelCapability> {
        if (model.capabilities.isNotEmpty()) return model.capabilities
        val key = "${model.id} ${model.name} ${model.repoId}".lowercase()
        return buildList {
            if (model.tier == OfflineAiModelTier.COMPACT || model.expectedSizeBytes in 1L..850_000_000L) {
                add(OfflineAiModelCapability.FAST)
                add(OfflineAiModelCapability.LIGHTWEIGHT)
            }
            if (key.contains("deepseek") || key.contains("r1") || key.contains("qwen3") || key.contains("phi-4")) {
                add(OfflineAiModelCapability.REASONING)
            }
            if (key.contains("coder") || key.contains("code")) {
                add(OfflineAiModelCapability.CODING)
            }
            if (key.contains("qwen") || key.contains("gemma") || key.contains("deepseek")) {
                add(OfflineAiModelCapability.MULTILINGUAL)
            }
            if (model.tier == OfflineAiModelTier.PRO) {
                add(OfflineAiModelCapability.FLAGSHIP)
            }
        }.distinct()
    }
}

data class OfflineAiModel(
    val id: String,
    val name: String,
    val subtitle: String,
    val fileName: String,
    val downloadUrl: String,
    val expectedSizeBytes: Long,
    val sizeDisplay: String,
    val ramRequirement: String,
    val tier: OfflineAiModelTier,
    val family: OfflineAiModelFamily,
    val iconUrlLight: String,
    val iconUrlDark: String,
    @DrawableRes val fallbackIconRes: Int,
    val repoId: String = "",
    val isCurated: Boolean = false,
    val supportsGpu: Boolean = true,
    val minRamGb: Int = when (tier) {
        OfflineAiModelTier.COMPACT -> 4
        OfflineAiModelTier.BALANCED -> 6
        OfflineAiModelTier.PRO -> 8
    },
    val capabilities: List<OfflineAiModelCapability> = emptyList()
)

object OfflineAiModelCatalog {
    val curatedModels: List<OfflineAiModel> = listOf(
        createCurated(
            id = "qwen3_0_6b",
            name = "Qwen3 0.6B",
            subtitle = "Fast & lightweight multilingual model for most phones",
            fileName = "Qwen3-0.6B.litertlm",
            repoId = "litert-community/Qwen3-0.6B",
            expectedSizeBytes = 614_236_160L,
            sizeDisplay = "586 MB",
            ramRequirement = "4 GB+ RAM",
            minRamGb = 4,
            tier = OfflineAiModelTier.COMPACT,
            family = OfflineAiModelFamily.QWEN,
            capabilities = listOf(
                OfflineAiModelCapability.FAST,
                OfflineAiModelCapability.MULTILINGUAL,
                OfflineAiModelCapability.REASONING
            )
        ),
        createCurated(
            id = "smollm2_360m",
            name = "SmolLM2 360M Instruct",
            subtitle = "Ultra-light model for entry-level phones & instant replies",
            fileName = "SmolLM2_360M_instruct.litertlm",
            repoId = "litert-community/SmolLM2-360M-Instruct",
            expectedSizeBytes = 373_719_040L,
            sizeDisplay = "356 MB",
            ramRequirement = "3 GB+ RAM",
            minRamGb = 3,
            tier = OfflineAiModelTier.COMPACT,
            family = OfflineAiModelFamily.SMOLLM,
            capabilities = listOf(
                OfflineAiModelCapability.FAST,
                OfflineAiModelCapability.LIGHTWEIGHT
            )
        ),
        createCurated(
            id = "qwen25_1_5b",
            name = "Qwen2.5 1.5B Instruct",
            subtitle = "Balanced reasoning & strong Indonesian / English replies",
            fileName = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            repoId = "litert-community/Qwen2.5-1.5B-Instruct",
            expectedSizeBytes = 1_597_931_520L,
            sizeDisplay = "1.49 GB",
            ramRequirement = "6 GB+ RAM",
            minRamGb = 6,
            tier = OfflineAiModelTier.BALANCED,
            family = OfflineAiModelFamily.QWEN,
            capabilities = listOf(OfflineAiModelCapability.MULTILINGUAL)
        ),
        createCurated(
            id = "deepseek_r1_1_5b",
            name = "DeepSeek-R1 Distill 1.5B",
            subtitle = "Step-by-step reasoning & logic model (DeepSeek-R1)",
            fileName = "DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm",
            repoId = "litert-community/DeepSeek-R1-Distill-Qwen-1.5B",
            expectedSizeBytes = 1_833_451_520L,
            sizeDisplay = "1.71 GB",
            ramRequirement = "6 GB+ RAM",
            minRamGb = 6,
            tier = OfflineAiModelTier.BALANCED,
            family = OfflineAiModelFamily.DEEPSEEK,
            capabilities = listOf(
                OfflineAiModelCapability.REASONING,
                OfflineAiModelCapability.MULTILINGUAL
            )
        ),
        createCurated(
            id = "qwen25_coder_1_5b",
            name = "Qwen2.5-Coder 1.5B",
            subtitle = "Offline coding, scripting & technical Q&A specialist",
            fileName = "Qwen2.5-Coder-1.5B-Instruct_int4.litertlm",
            repoId = "litert-community/Qwen2.5-Coder-1.5B-Instruct",
            expectedSizeBytes = 1_118_076_928L,
            sizeDisplay = "1.04 GB",
            ramRequirement = "6 GB+ RAM",
            minRamGb = 6,
            tier = OfflineAiModelTier.BALANCED,
            family = OfflineAiModelFamily.QWEN,
            capabilities = listOf(
                OfflineAiModelCapability.CODING,
                OfflineAiModelCapability.MULTILINGUAL
            )
        ),
        createCurated(
            id = "qwen3_1_7b",
            name = "Qwen3 1.7B",
            subtitle = "Upgraded reasoning & rich multilingual chat for 8 GB+ phones",
            fileName = "Qwen3_1.7B.litertlm",
            repoId = "litert-community/Qwen3-1.7B",
            expectedSizeBytes = 2_056_729_520L,
            sizeDisplay = "1.92 GB",
            ramRequirement = "8 GB+ RAM",
            minRamGb = 8,
            tier = OfflineAiModelTier.PRO,
            family = OfflineAiModelFamily.QWEN,
            capabilities = listOf(
                OfflineAiModelCapability.REASONING,
                OfflineAiModelCapability.MULTILINGUAL,
                OfflineAiModelCapability.FLAGSHIP
            )
        ),
        createCurated(
            id = "gemma4_e2b",
            name = "Gemma 4 E2B IT",
            subtitle = "High-quality detailed answers for flagship devices",
            fileName = "gemma-4-E2B-it.litertlm",
            repoId = "litert-community/gemma-4-E2B-it-litert-lm",
            expectedSizeBytes = 2_588_147_712L,
            sizeDisplay = "2.41 GB",
            ramRequirement = "8 GB+ RAM",
            minRamGb = 8,
            tier = OfflineAiModelTier.PRO,
            family = OfflineAiModelFamily.GEMMA,
            capabilities = listOf(
                OfflineAiModelCapability.MULTILINGUAL,
                OfflineAiModelCapability.FLAGSHIP
            )
        )
    )

    // Backwards-compatible alias
    val models: List<OfflineAiModel>
        get() = curatedModels

    private fun createCurated(
        id: String,
        name: String,
        subtitle: String,
        fileName: String,
        repoId: String,
        expectedSizeBytes: Long,
        sizeDisplay: String,
        ramRequirement: String,
        minRamGb: Int,
        tier: OfflineAiModelTier,
        family: OfflineAiModelFamily,
        capabilities: List<OfflineAiModelCapability>
    ): OfflineAiModel {
        val brand = OfflineAiBrandAssets.forFamily(family)
        return OfflineAiModel(
            id = id,
            name = name,
            subtitle = subtitle,
            fileName = fileName,
            downloadUrl = "https://huggingface.co/$repoId/resolve/main/$fileName",
            expectedSizeBytes = expectedSizeBytes,
            sizeDisplay = sizeDisplay,
            ramRequirement = ramRequirement,
            tier = tier,
            family = family,
            iconUrlLight = brand.iconUrlLight,
            iconUrlDark = brand.iconUrlDark,
            fallbackIconRes = brand.fallbackIconRes,
            repoId = repoId,
            isCurated = true,
            minRamGb = minRamGb,
            capabilities = capabilities
        )
    }

    fun findById(id: String?, catalog: List<OfflineAiModel> = curatedModels): OfflineAiModel? =
        catalog.firstOrNull { it.id == id } ?: curatedModels.firstOrNull { it.id == id }

    fun findByName(name: String?, catalog: List<OfflineAiModel> = curatedModels): OfflineAiModel? {
        if (name.isNullOrBlank()) return null
        return catalog.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: curatedModels.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}

object OfflineAiModelStorage {
    private const val MODELS_DIR_NAME = "offline_ai_models"
    private const val MIN_FALLBACK_MODEL_BYTES = 10L * 1024L * 1024L

    fun modelsDir(context: Context): File {
        val dir = File(context.filesDir, MODELS_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun modelFile(context: Context, model: OfflineAiModel): File {
        return File(modelsDir(context), model.fileName)
    }

    fun partialFile(context: Context, model: OfflineAiModel): File {
        return File(modelsDir(context), "${model.fileName}.part")
    }

    fun isModelDownloaded(context: Context, model: OfflineAiModel): Boolean {
        val file = modelFile(context, model)
        if (!file.exists() || !file.isFile) return false
        val minAcceptableBytes = if (model.expectedSizeBytes > 0L) {
            (model.expectedSizeBytes * 0.95).toLong()
        } else {
            MIN_FALLBACK_MODEL_BYTES
        }
        return file.length() >= minAcceptableBytes
    }

    fun downloadedModelIds(
        context: Context,
        catalog: List<OfflineAiModel> = OfflineAiModelCatalog.curatedModels
    ): Set<String> {
        return catalog
            .filter { isModelDownloaded(context, it) }
            .map { it.id }
            .toSet()
    }

    fun partialBytes(context: Context, model: OfflineAiModel): Long {
        val part = partialFile(context, model)
        return if (part.exists() && part.isFile) part.length() else 0L
    }

    fun deleteModel(context: Context, model: OfflineAiModel): Boolean {
        val partDeleted = partialFile(context, model).let { !it.exists() || it.delete() }
        val fileDeleted = modelFile(context, model).let { !it.exists() || it.delete() }
        return partDeleted && fileDeleted
    }

    fun availableStorageBytes(context: Context): Long {
        return try {
            val stat = StatFs(modelsDir(context).absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            0L
        }
    }

    fun totalDeviceRamGb(context: Context): Int {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            val rawGb = memInfo.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
            // Physical 6/8/12 GB phones report slightly less usable RAM (e.g. 5.5, 7.4, 11.2 GiB)
            rawGb.roundToInt().coerceAtLeast(1)
        } catch (_: Exception) {
            0
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(java.util.Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(java.util.Locale.US, "%.0f MB", mb)
            else -> String.format(java.util.Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }
}
