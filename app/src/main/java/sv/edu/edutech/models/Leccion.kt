package sv.edu.edutech.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Leccion(
    val id: String = "",
    val idCurso: String = "",
    val titulo: String = "",
    val introduccion: String = "",
    val contenido: String = "",
    val duracion: String = "",
    val descripcion: String = "",
    val videoUrl: String = "",
    val duracionMinutos: Int = 0,
    val realizado: Boolean = false,
    // ← sin “?” y con default
    val fechaCreacion: Long = 0L,
    val imagenUrl: String? = null,
    val recursoPdfUrl: String? = null,
    val autor: String? = null,
    val publicado: Boolean = true
) : Parcelable

