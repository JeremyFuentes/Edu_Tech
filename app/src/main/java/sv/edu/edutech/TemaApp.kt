package sv.edu.edutech

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object TemaApp {

private const val PREFS = "configuracion_app"
private const val KEY_TEMA = "tema"

    const val TEMA_SISTEMA = "sistema"
    const val TEMA_CLARO = "claro"
    const val TEMA_OSCURO = "oscuro"

fun aplicarTemaGuardado(context: Context) {
    val tema = obtenerTema(context)

    val modo = when (tema) {
        TEMA_CLARO -> AppCompatDelegate.MODE_NIGHT_NO
        TEMA_OSCURO -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    AppCompatDelegate.setDefaultNightMode(modo)
}

fun guardarTema(context: Context, tema: String) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEMA, tema)
            .apply()

    aplicarTemaGuardado(context)
}

fun obtenerTema(context: Context): String {
    return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TEMA, TEMA_SISTEMA) ?: TEMA_SISTEMA
}
}