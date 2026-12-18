package io.github.samolego.canta.data.app

/** What subset of apps an export covers. */
enum class ExportScope {
    /** The apps currently ticked in the list. */
    SELECTED,

    /** The apps shown right now: current search and filter applied. */
    CURRENT_LIST,

    /** Every app, installed or not. */
    ALL,

    /** Only installed apps. */
    INSTALLED,

    /** Only uninstalled apps. */
    UNINSTALLED,
}

/**
 * What an export covers: a [scope] plus an optional [badge] restriction.
 * When [badge] is null, [includeUnclassified] decides whether apps without
 * any badge are kept.
 */
data class ExportOptions(
    val scope: ExportScope,
    val badge: AppBadgeInfo? = null,
    val includeUnclassified: Boolean = true,
)

/** Builds the plain-text export of a list of apps. */
object AppExport {

    /** Picks the apps an [options] export covers. */
    fun appsFor(
        apps: List<AppInfo>,
        currentList: List<AppInfo>,
        selected: Set<String>,
        options: ExportOptions,
    ): List<AppInfo> {
        val scoped = when (options.scope) {
            ExportScope.SELECTED -> apps.filter { it.packageName in selected }
            ExportScope.CURRENT_LIST -> currentList
            ExportScope.ALL -> apps
            ExportScope.INSTALLED -> apps.filter { !it.isUninstalled }
            ExportScope.UNINSTALLED -> apps.filter { it.isUninstalled }
        }
        return scoped.filter { app ->
            when (options.badge) {
                null -> options.includeUnclassified || app.badgeInfo != null
                else -> app.badgeInfo == options.badge
            }
        }
    }

    /**
     * One app per line: `name | package | badge | status | version`,
     * preceded by a small commented header describing the export.
     */
    fun buildText(
        apps: List<AppInfo>,
        options: ExportOptions,
        timestamp: String,
        statusLabel: (AppInfo) -> String,
        badgeLabel: (AppBadgeInfo) -> String,
        scopeLabel: (ExportScope) -> String,
    ): String {
        val header = buildList {
            add("# Canta export - $timestamp - ${apps.size} app(s) - ${scopeLabel(options.scope)}")
            options.badge?.let { add("# badge: ${badgeLabel(it)}") }
        }.joinToString("\n")
        val lines = apps.sortedBy { it.name.lowercase() }.map { app ->
            listOf(
                app.name,
                app.packageName,
                app.badgeInfo?.let(badgeLabel) ?: "-",
                statusLabel(app),
                app.versionName,
            ).joinToString(" | ")
        }
        return (listOf(header) + lines).joinToString("\n")
    }
}