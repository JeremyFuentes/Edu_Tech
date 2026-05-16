package sv.edu.edutech.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await
import sv.edu.edutech.models.Usuario

// Servicio de autenticación centralizado para la app.
// Aquí concentramos login con Google, estado de sesión y logout.
object AuthService {

    // Instancia perezosa de FirebaseAuth para no crearla si no se usa todavía.
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // Usuario actual de Firebase (si hay sesión activa).
    val currentUser get() = auth.currentUser

    // Nos dice rápido si alguien ya está logueado.
    fun isLoggedIn(): Boolean = currentUser != null

    // Inicia sesión con Google usando el idToken que nos devuelve Google Sign-In.
    // Devuelve nuestro modelo de Usuario listo para guardar/usar en la app.
    suspend fun signInWithGoogle(idToken: String): Usuario {
        // Convertimos el token de Google a credencial válida para Firebase.
        val credential = GoogleAuthProvider.getCredential(idToken, null)

        // Hacemos el login en Firebase y esperamos el resultado con coroutines.
        val result = auth.signInWithCredential(credential).await()
        val user = result.user ?: throw Exception("No se pudo iniciar sesión")

        // Armamos un Usuario con lo que nos da Firebase (nombre, correo, foto).
        // Si falta algo, ponemos valores por defecto para no romper la UI.
        val usuario = Usuario(
            uid = user.uid,
            nombres = user.displayName ?: "Usuario sin nombre",
            email = user.email ?: "sin_correo@edutech.com",
            proveedor = "Google",
            imagen = user.photoUrl?.toString().orEmpty(),
            estado = "Online"
        )

        // Guardamos o actualizamos el usuario en Firestore para tener su perfil
        // disponible en toda la app (por ejemplo, para mostrar nombre/foto).
        FirebaseService.upsertUsuario(usuario)

        return usuario
    }

    // Cierra la sesión actual en Firebase.
    fun signOut() {
        auth.signOut()
    }
}
