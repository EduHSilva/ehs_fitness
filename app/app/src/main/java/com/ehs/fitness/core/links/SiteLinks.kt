package com.ehs.fitness.core.links

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.ehs.fitness.BuildConfig

// As páginas institucionais e o front web são servidos pelo mesmo host da API (nginx),
// por isso derivam do baseUrl quando `fitness.siteBaseUrl` não é configurado.
private val siteBase: String
    get() = BuildConfig.SITE_BASE_URL.trim().ifBlank { BuildConfig.API_BASE_URL.trim() }

fun siteUrl(path: String): String =
    siteBase.trimEnd('/') + "/" + path.trimStart('/')

val privacyPolicyUrl: String get() = siteUrl("app/privacidade/")
val resetPasswordUrl: String get() = siteUrl("user/reset-password")

/** Base do front web do Fitness (publicado em `/app/fitness/`). */
val fitnessAppUrl: String get() = siteUrl("app/fitness/")

/** Página de planos/assinatura no web, onde o Checkout e o portal são iniciados. */
val fitnessPlanUrl: String get() = siteUrl("app/fitness/plan")

fun openExternal(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
