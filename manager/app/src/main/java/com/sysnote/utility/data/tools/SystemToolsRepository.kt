package com.sysnote.utility.data.tools

import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.sysnote.utility.data.packageinfo.InstalledPackageRepository
import com.sysnote.utility.data.shell.KsuCliRepository
import com.topjohnwu.superuser.ShellUtils
import com.topjohnwu.superuser.io.SuFile
import com.topjohnwu.superuser.io.SuFileInputStream
import com.topjohnwu.superuser.io.SuFileOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PreinitStatusSnapshot(
    val metaModuleId: String?,
    val metaModuleName: String?,
    val metaModuleVersion: String?,
    val preinitDir: String?,
    val preinitStatusText: String?,
)

data class KernelModuleEntry(
    val name: String,
    val sizeBytes: Long,
    val refCount: Int,
    val usedBy: List<String>,
    val state: String,
    val isLoaded: Boolean,
    val isBlacklisted: Boolean,
    val sourceHint: String?,
)

data class KernelModulesSnapshot(
    val entries: List<KernelModuleEntry>,
    val loadedCount: Int,
    val blacklistedCount: Int,
)

class SystemToolsRepository(
    private val application: Application,
    private val ksuCliRepository: KsuCliRepository,
    private val installedPackageRepository: InstalledPackageRepository,
) {
    private companion object {
        val SAFE_MODULE_NAME_REGEX = Regex("^[a-zA-Z0-9_-]+$")
        val MODULE_SEARCH_DIRS = listOf(
            "/vendor/lib/modules",
            "/odm/lib/modules",
            "/vendor_dlkm/lib/modules",
            "/system_dlkm/lib/modules",
            "/system/lib/modules",
            "/lib/modules",
        )
        val CONFIG_BUNDLE_ITEMS = listOf(
            ".allowlist",
            ".susfs.json",
            ".umount",
            ".dynamic_manager",
            ".feature_config",
            "profile",
            "module_configs",
        )
    }

    suspend fun backupModulesTar(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        val tempTar = "/data/adb/ksu/.backup_modules.tmp.tar"
        try {
            val shell = ksuCliRepository.getRootShell()
            val checkModules = ShellUtils.fastCmd(
                shell,
                "ls -1 /data/adb/modules 2>/dev/null | wc -l",
            ).trim().toIntOrNull() ?: 0
            check(checkModules > 0) { "No installed modules found in /data/adb/modules" }

            val cmd = buildTarWrapperCommand(
                "\"\$TAR\" -cf '$tempTar' -C /data/adb modules",
            )
            val result = shell.newJob().add(cmd).to(ArrayList<String>(), ArrayList<String>()).exec()
            check(result.isSuccess) {
                (result.err + result.out).joinToString("\n").ifBlank { "tar failed" }
            }

            SuFileInputStream.open(SuFile(tempTar)).use { input ->
                val out = application.contentResolver.openOutputStream(uri)
                    ?: error("Failed to open output stream")
                out.use(input::copyTo)
            }
            Result.success(checkModules)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { ShellUtils.fastCmd(ksuCliRepository.getRootShell(), "rm -f '$tempTar'") }
        }
    }

    suspend fun restoreModulesTar(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        val tempTar = "/data/adb/ksu/.restore_modules.tmp.tar"
        try {
            streamUriToRootTemp(uri, tempTar)
            val shell = ksuCliRepository.getRootShell()
            val entries = shell.newJob()
                .add(buildTarWrapperCommand("\"\$TAR\" -tf '$tempTar'"))
                .to(ArrayList<String>(), ArrayList<String>())
                .exec()
            check(entries.isSuccess && entries.out.isNotEmpty()) { "Invalid or empty tar archive" }
            val hasUnsafe = entries.out.any { line ->
                val clean = line.trim().removePrefix("./")
                clean.startsWith("/") || clean.split('/').any { it == ".." } ||
                    (clean.isNotEmpty() && clean != "modules" && !clean.startsWith("modules/"))
            }
            check(!hasUnsafe) { "Archive must contain relative modules/ entries only" }

            val extract = shell.newJob()
                .add(
                    buildTarWrapperCommand(
                        "\"\$TAR\" -xf '$tempTar' -C /data/adb && restorecon -R /data/adb/modules 2>/dev/null || true",
                    ),
                )
                .to(ArrayList<String>(), ArrayList<String>())
                .exec()
            check(extract.isSuccess) {
                (extract.err + extract.out).joinToString("\n").ifBlank { "Failed to extract archive" }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { ShellUtils.fastCmd(ksuCliRepository.getRootShell(), "rm -f '$tempTar'") }
        }
    }

    suspend fun backupConfigBundleTar(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        val tempTar = "/data/adb/ksu/.backup_config.tmp.tar"
        try {
            val shell = ksuCliRepository.getRootShell()
            val existing = CONFIG_BUNDLE_ITEMS.filter { item ->
                ShellUtils.fastCmdResult(shell, "[ -e '/data/adb/ksu/$item' ]")
            }
            check(existing.isNotEmpty()) { "No configuration files found in /data/adb/ksu" }

            val quotedItems = existing.joinToString(" ") { "'$it'" }
            val cmd = buildTarWrapperCommand(
                "\"\$TAR\" -cf '$tempTar' -C /data/adb/ksu $quotedItems",
            )
            val result = shell.newJob().add(cmd).to(ArrayList<String>(), ArrayList<String>()).exec()
            check(result.isSuccess) {
                (result.err + result.out).joinToString("\n").ifBlank { "Failed to archive configs" }
            }

            SuFileInputStream.open(SuFile(tempTar)).use { input ->
                val out = application.contentResolver.openOutputStream(uri)
                    ?: error("Failed to open output stream")
                out.use(input::copyTo)
            }
            Result.success(existing.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { ShellUtils.fastCmd(ksuCliRepository.getRootShell(), "rm -f '$tempTar'") }
        }
    }

    suspend fun restoreConfigBundleTar(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        val tempTar = "/data/adb/ksu/.restore_config.tmp.tar"
        try {
            streamUriToRootTemp(uri, tempTar)
            val shell = ksuCliRepository.getRootShell()
            val entries = shell.newJob()
                .add(buildTarWrapperCommand("\"\$TAR\" -tf '$tempTar'"))
                .to(ArrayList<String>(), ArrayList<String>())
                .exec()
            check(entries.isSuccess && entries.out.isNotEmpty()) { "Invalid or empty tar archive" }
            val hasUnsafe = entries.out.any { line ->
                val clean = line.trim().removePrefix("./")
                clean.startsWith("/") || clean.split('/').any { it == ".." } || clean.isEmpty() ||
                    CONFIG_BUNDLE_ITEMS.none { allowed -> clean == allowed || clean.startsWith("$allowed/") }
            }
            check(!hasUnsafe) { "Archive contains unsupported or unsafe entries" }

            val extract = shell.newJob()
                .add(
                    buildTarWrapperCommand(
                        "\"\$TAR\" -xf '$tempTar' -C /data/adb/ksu && restorecon -R /data/adb/ksu 2>/dev/null || true",
                    ),
                )
                .to(ArrayList<String>(), ArrayList<String>())
                .exec()
            check(extract.isSuccess) {
                (extract.err + extract.out).joinToString("\n").ifBlank { "Failed to restore config bundle" }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { ShellUtils.fastCmd(ksuCliRepository.getRootShell(), "rm -f '$tempTar'") }
        }
    }

    suspend fun readSelinuxState(): String = withContext(Dispatchers.IO) {
        val out = ShellUtils.fastCmd(ksuCliRepository.getRootShell(), "getenforce 2>/dev/null").trim()
        when {
            out.equals("Enforcing", ignoreCase = true) -> "Enforcing"
            out.equals("Permissive", ignoreCase = true) -> "Permissive"
            out.isNotBlank() -> out
            else -> "Unknown"
        }
    }

    suspend fun setSelinuxEnforcing(enforcing: Boolean): Result<String> = withContext(Dispatchers.IO) {
        try {
            val mode = if (enforcing) "1" else "0"
            val ok = ShellUtils.fastCmdResult(ksuCliRepository.getRootShell(), "setenforce $mode")
            check(ok) { "setenforce $mode failed" }
            Result.success(readSelinuxState())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readPreinitAndMetaStatus(): PreinitStatusSnapshot = withContext(Dispatchers.IO) {
        val shell = ksuCliRepository.getRootShell()
        val metaPropOut = shell.newJob()
            .add("cat /data/adb/metamodule/module.prop 2>/dev/null")
            .to(ArrayList<String>(), null)
            .exec()
            .out
        var metaId: String? = null
        var metaName: String? = null
        var metaVersion: String? = null
        metaPropOut.forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                when (key) {
                    "id" -> metaId = value
                    "name" -> metaName = value
                    "version" -> metaVersion = value
                }
            }
        }
        val preinitDir = ShellUtils.fastCmd(
            shell,
            "for d in /metadata/vold/ksu /metadata/watchdog/ksu /metadata/ksu; do [ -d \"\$d\" ] && echo \"\$d\" && break; done",
        ).trim().ifBlank { null }

        val preinitStatusText = shell.newJob()
            .add("cat /data/adb/ksu/preinit_status 2>/dev/null")
            .to(ArrayList<String>(), null)
            .exec()
            .out
            .joinToString("\n")
            .trim()
            .ifBlank { null }

        PreinitStatusSnapshot(
            metaModuleId = metaId,
            metaModuleName = metaName,
            metaModuleVersion = metaVersion,
            preinitDir = preinitDir,
            preinitStatusText = preinitStatusText,
        )
    }

    suspend fun loadKernelModules(): Result<KernelModulesSnapshot> = withContext(Dispatchers.IO) {
        try {
            val shell = ksuCliRepository.getRootShell()
            val procModules = shell.newJob()
                .add("cat /proc/modules 2>/dev/null")
                .to(ArrayList<String>(), null)
                .exec()
                .out

            val blacklistParam = ShellUtils.fastCmd(
                shell,
                "cat /sys/module/kernel/parameters/module_blacklist 2>/dev/null",
            ).trim()
            val paramBlacklisted = blacklistParam.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "(null)" }
                .toSet()

            val loadedMap = LinkedHashMap<String, KernelModuleEntry>()
            for (line in procModules) {
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size < 4) continue
                val name = parts[0]
                val size = parts[1].toLongOrNull() ?: 0L
                val refs = parts[2].toIntOrNull() ?: 0
                val depsRaw = parts[3].trimEnd(',')
                val deps = if (depsRaw == "-" || depsRaw.isBlank()) {
                    emptyList()
                } else {
                    depsRaw.split(',').filter { it.isNotBlank() }
                }
                val state = parts.getOrNull(4).orEmpty()
                loadedMap[name] = KernelModuleEntry(
                    name = name,
                    sizeBytes = size,
                    refCount = refs,
                    usedBy = deps,
                    state = state,
                    isLoaded = true,
                    isBlacklisted = name in paramBlacklisted,
                    sourceHint = if (name in paramBlacklisted) "kernel param" else "live",
                )
            }

            val dirListArg = MODULE_SEARCH_DIRS.joinToString(" ")
            val fileBlacklistOut = shell.newJob()
                .add(
                    "for d in $dirListArg; do " +
                        "[ -r \"\$d/modules.blocklist\" ] && sed -n 's/^blocklist[[:space:]]\\+//p' \"\$d/modules.blocklist\" | sed \"s|^|\$d:|\"; " +
                        "done 2>/dev/null",
                )
                .to(ArrayList<String>(), null)
                .exec()
                .out

            val blocklistedSources = LinkedHashMap<String, String>()
            paramBlacklisted.forEach { blocklistedSources[it] = "kernel parameter" }
            fileBlacklistOut.forEach { row ->
                val idx = row.indexOf(':')
                if (idx > 0) {
                    val dir = row.substring(0, idx)
                    val modName = row.substring(idx + 1).trim().removeSuffix(".ko").replace('-', '_')
                    if (modName.isNotEmpty() && modName !in blocklistedSources) {
                        blocklistedSources[modName] = "$dir/modules.blocklist"
                    }
                }
            }

            blocklistedSources.forEach { (modName, src) ->
                val existing = loadedMap[modName]
                if (existing != null) {
                    loadedMap[modName] = existing.copy(isBlacklisted = true, sourceHint = src)
                } else {
                    loadedMap[modName] = KernelModuleEntry(
                        name = modName,
                        sizeBytes = 0L,
                        refCount = 0,
                        usedBy = emptyList(),
                        state = "Blocklisted",
                        isLoaded = false,
                        isBlacklisted = true,
                        sourceHint = src,
                    )
                }
            }

            val sorted = loadedMap.values.sortedWith(
                compareByDescending<KernelModuleEntry> { it.isLoaded }
                    .thenByDescending { it.isBlacklisted }
                    .thenBy { it.name.lowercase(Locale.ROOT) },
            )
            Result.success(
                KernelModulesSnapshot(
                    entries = sorted,
                    loadedCount = sorted.count { it.isLoaded },
                    blacklistedCount = sorted.count { it.isBlacklisted },
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unloadKernelModule(name: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(SAFE_MODULE_NAME_REGEX.matches(name)) { "Invalid module name" }
            val result = ksuCliRepository.getRootShell().newJob()
                .add("rmmod $name")
                .to(ArrayList<String>(), ArrayList<String>())
                .exec()
            check(result.isSuccess) {
                (result.err + result.out).joinToString("\n").ifBlank { "rmmod $name failed" }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readDmesg(limitLines: Int = 250): Result<String> = withContext(Dispatchers.IO) {
        try {
            val shell = ksuCliRepository.getRootShell()
            val out = shell.newJob()
                .add("(dmesg -T 2>/dev/null || dmesg 2>/dev/null) | tail -n $limitLines")
                .to(ArrayList<String>(), null)
                .exec()
                .out
            val text = out.joinToString("\n").trim()
            check(text.isNotEmpty()) { "dmesg returned empty output" }
            Result.success(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cleanKsuLogs(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val ok = ShellUtils.fastCmdResult(
                ksuCliRepository.getRootShell(),
                "rm -f /data/adb/ksu/log/*.log /data/adb/ksu/log/*.txt 2>/dev/null || true",
            )
            check(ok) { "Failed to clean daemon logs" }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readSelfSignature(): Result<Pair<Int, String>> = withContext(Dispatchers.IO) {
        try {
            val apkPath = application.applicationInfo.sourceDir
            val out = ksuCliRepository.getRootShell().newJob()
                .add("${ksuCliRepository.getKsuDaemonPath()} debug get-sign '$apkPath'")
                .to(ArrayList<String>(), null)
                .exec()
                .out
                .firstOrNull()
                ?.trim()
                .orEmpty()
            val sizeMatch = Regex("size:\\s*(0x[0-9a-fA-F]+|\\d+)").find(out)
            val hashMatch = Regex("hash:\\s*([0-9a-fA-F]{64})").find(out)
            if (sizeMatch != null && hashMatch != null) {
                val rawSize = sizeMatch.groupValues[1]
                val sizeInt = if (rawSize.startsWith("0x", ignoreCase = true)) {
                    rawSize.substring(2).toInt(16)
                } else {
                    rawSize.toInt()
                }
                return@withContext Result.success(sizeInt to hashMatch.groupValues[1].lowercase(Locale.ROOT))
            }

            // Fallback via PackageManager signingInfo if ksud returned nothing
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                application.packageManager.getPackageInfo(
                    application.packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                application.packageManager.getPackageInfo(application.packageName, flags)
            }
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            } ?: error("Signing certificate unavailable")
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(certBytes)
                .joinToString("") { "%02x".format(it) }
            Result.success(certBytes.size to digest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun enrollSelfAsDynamicManager(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            installedPackageRepository.refresh().getOrNull()
            val apkPath = application.applicationInfo.sourceDir
            val ok = ksuCliRepository.setDynamicManagerApk(apkPath)
            check(ok) { "dynamic-manager set-apk failed" }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildTarWrapperCommand(tarCmd: String): String = "BB='/data/adb/ksu/bin/busybox'; " +
        "if [ -x \"\$BB\" ]; then TAR=\"\$BB tar\"; else TAR='tar'; fi; " +
        tarCmd

    private fun streamUriToRootTemp(uri: Uri, rootPath: String) {
        val cacheTmp = File(application.cacheDir, "sysnote_restore.tar")
        try {
            val input = application.contentResolver.openInputStream(uri)
                ?: error("Unable to open selected file")
            input.use { stream ->
                cacheTmp.outputStream().use { stream.copyTo(it) }
            }
            cacheTmp.inputStream().use { inStream ->
                SuFileOutputStream.open(SuFile(rootPath)).use { out ->
                    inStream.copyTo(out)
                }
            }
        } finally {
            cacheTmp.delete()
        }
    }
}
