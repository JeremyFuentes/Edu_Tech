package sv.edu.edutech.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Curso(
    val id: String? = null,
    val titulo: String = "",
    val docenteId: String = "",
    val rating: Float = 0f,
    val portadaUrl: String = "",
    val descripcion: String = "",
    val categoria: String = "",
    val publicado: Boolean = true,
    val creadoEn: Long = System.currentTimeMillis()
) : Parcelable
