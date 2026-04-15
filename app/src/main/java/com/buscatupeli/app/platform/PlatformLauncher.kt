package com.buscatupeli.app.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import com.buscatupeli.app.tmdb.Provider

/**
 * Intenta abrir la app nativa de la plataforma apuntando al título si es posible,
 * o cae al navegador / al Play Store si la app no está instalada.
 *
 * IMPORTANTE: ninguna app de terceros permite que otra app inicie sesión por ti.
 * Cada plataforma gestiona sus propias credenciales. Lo máximo que podemos hacer
 * es hacer deep-link al contenido y dejar que la app de la plataforma muestre su
 * pantalla de login si hiciera falta.
 */
object PlatformLauncher {

    /** Mapea el TMDB provider_id a nuestro ID interno estable. */
    private fun normalize(provider: Provider): PlatformKey? = when (provider.providerId) {
        // Netflix
        8, 175, 307 -> PlatformKey.NETFLIX
        // Prime Video (Amazon)
        9, 10, 119, 1853 -> PlatformKey.PRIME_VIDEO
        // Disney+
        337, 2739 -> PlatformKey.DISNEY_PLUS
        // Max (antes HBO Max)
        384, 1899, 3186, 15 -> PlatformKey.MAX
        // Apple TV+
        2, 350 -> PlatformKey.APPLE_TV
        // Movistar Plus+
        149, 1880, 1881 -> PlatformKey.MOVISTAR_PLUS
        else -> null
    } ?: guessByName(provider.providerName)

    private fun guessByName(name: String): PlatformKey? {
        val n = name.lowercase()
        return when {
            "netflix" in n -> PlatformKey.NETFLIX
            "prime" in n || "amazon" in n -> PlatformKey.PRIME_VIDEO
            "disney" in n -> PlatformKey.DISNEY_PLUS
            "max" in n || "hbo" in n -> PlatformKey.MAX
            "apple tv" in n || "itunes" in n -> PlatformKey.APPLE_TV
            "movistar" in n -> PlatformKey.MOVISTAR_PLUS
            else -> null
        }
    }

    data class ResolvedPlatform(
        val key: PlatformKey,
        val displayName: String,
        val logoPath: String?
    )

    /** Fusiona los providers devueltos por TMDB en un conjunto estable por plataforma. */
    fun resolve(providers: List<Provider>): List<ResolvedPlatform> {
        val seen = linkedMapOf<PlatformKey, ResolvedPlatform>()
        providers.sortedBy { it.displayPriority }.forEach { p ->
            val key = normalize(p) ?: return@forEach
            if (!seen.containsKey(key)) {
                seen[key] = ResolvedPlatform(key, p.providerName, p.logoPath)
            }
        }
        return seen.values.toList()
    }

    /**
     * Intenta lanzar la app de la plataforma con el mejor deep-link que tengamos.
     *
     * @param fallbackWebUrl URL pública (ej. el enlace de JustWatch que TMDB entrega)
     *        usada si no podemos construir un deep-link directo.
     */
    fun launch(
        context: Context,
        key: PlatformKey,
        title: String,
        fallbackWebUrl: String?
    ) {
        val intent = buildIntent(context, key, title, fallbackWebUrl)
        if (intent == null) {
            Toast.makeText(
                context,
                "No se pudo abrir ${key.displayName}",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Throwable) {
            // Último recurso: Play Store de la app preferida.
            val pkg = key.preferredPackages.firstOrNull()
            if (pkg != null) {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    private fun buildIntent(
        context: Context,
        key: PlatformKey,
        title: String,
        fallbackWebUrl: String?
    ): Intent? {
        val pm = context.packageManager
        val installed = key.preferredPackages.firstOrNull { isInstalled(pm, it) }

        // 1) App instalada → intentamos lanzarla directamente.
        if (installed != null) {
            // a) Si la plataforma soporta un deep-link por esquema (caso Netflix)
            key.customScheme?.let { scheme ->
                val uri = Uri.parse(scheme)
                val i = Intent(Intent.ACTION_VIEW, uri).setPackage(installed)
                if (i.resolveActivity(pm) != null) return i
            }
            // b) Si no, abrimos la app en su launcher.
            val launcher = pm.getLeanbackLaunchIntentForPackage(installed)
                ?: pm.getLaunchIntentForPackage(installed)
            if (launcher != null) return launcher
        }

        // 2) No instalada → abrir en navegador con la URL de la plataforma o la
        //    que nos haya dado JustWatch vía TMDB.
        val web = fallbackWebUrl ?: key.webSearchUrl(title)
        return Intent(Intent.ACTION_VIEW, Uri.parse(web))
    }

    private fun isInstalled(pm: PackageManager, pkg: String): Boolean = try {
        pm.getPackageInfo(pkg, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}

enum class PlatformKey(
    val displayName: String,
    val preferredPackages: List<String>,
    val customScheme: String?,
    /** Ids de proveedor en TMDB/JustWatch — se usan en /discover?with_watch_providers. */
    val tmdbProviderIds: List<Int>
) {
    NETFLIX(
        displayName = "Netflix",
        preferredPackages = listOf("com.netflix.ninja", "com.netflix.mediaclient"),
        customScheme = "nflx://www.netflix.com/browse",
        tmdbProviderIds = listOf(8, 175, 307)
    ),
    PRIME_VIDEO(
        displayName = "Prime Video",
        preferredPackages = listOf(
            "com.amazon.amazonvideo.livingroom",
            "com.amazon.avod.thirdpartyclient"
        ),
        customScheme = null,
        tmdbProviderIds = listOf(9, 10, 119, 1853)
    ),
    DISNEY_PLUS(
        displayName = "Disney+",
        preferredPackages = listOf("com.disney.disneyplus"),
        customScheme = null,
        tmdbProviderIds = listOf(337, 2739)
    ),
    MAX(
        displayName = "Max",
        preferredPackages = listOf("com.wbd.stream", "com.hbo.hbonow"),
        customScheme = null,
        tmdbProviderIds = listOf(384, 1899, 3186, 15)
    ),
    APPLE_TV(
        displayName = "Apple TV",
        preferredPackages = listOf(
            "com.apple.atve.androidtv.appletv",
            "com.apple.atve.amazon.appletv"
        ),
        customScheme = null,
        tmdbProviderIds = listOf(2, 350)
    ),
    MOVISTAR_PLUS(
        displayName = "Movistar Plus+",
        preferredPackages = listOf("es.plus.yomvi", "es.plus.movistarplus.tv"),
        customScheme = null,
        tmdbProviderIds = listOf(149, 1880, 1881)
    );

    fun webSearchUrl(title: String): String {
        val q = Uri.encode(title)
        return when (this) {
            NETFLIX -> "https://www.netflix.com/search?q=$q"
            PRIME_VIDEO -> "https://www.primevideo.com/search/ref=atv_nb_sr?phrase=$q"
            DISNEY_PLUS -> "https://www.disneyplus.com/search?q=$q"
            MAX -> "https://play.max.com/search?q=$q"
            APPLE_TV -> "https://tv.apple.com/search?term=$q"
            MOVISTAR_PLUS -> "https://ver.movistarplus.es/busqueda/?q=$q"
        }
    }
}
