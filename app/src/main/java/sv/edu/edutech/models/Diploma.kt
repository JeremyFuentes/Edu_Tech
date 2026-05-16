package sv.edu.edutech.models

data class Diploma(
    val cursoId: String = "",
    val nombreCurso: String = "",
    val nombreUsuario: String = "",
    val fechaEmision: Long = 0L,
    val estado: String = "emitido"
)