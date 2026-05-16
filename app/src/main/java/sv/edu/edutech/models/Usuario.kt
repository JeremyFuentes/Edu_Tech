package sv.edu.edutech.models

data class Usuario(
    val uid: String = "",
    val nombres: String = "",
    val email: String = "",
    val proveedor: String = "",
    val imagen: String = "",
    val estado: String = "",
    val rol: String = "",
    val tiempoR: Long = System.currentTimeMillis()
)