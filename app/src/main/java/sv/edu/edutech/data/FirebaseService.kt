package sv.edu.edutech.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import sv.edu.edutech.models.Curso
import sv.edu.edutech.models.Usuario

// Capa de acceso a Firebase para toda la app (Auth, Firestore y Storage).
// La idea es centralizar aquí lecturas/escrituras y mantener limpio el resto del código.
object FirebaseService {

    // Listo para usar en cualquier parte sin volver a inicializar.
    val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val db: FirebaseFirestore = FirebaseFirestore.getInstance()
    val storage: FirebaseStorage = FirebaseStorage.getInstance()

    // ==== Cursos ====

    // Crea o actualiza un curso. Si no trae id, generamos uno.
    suspend fun upsertCurso(curso: Curso) {
        val id = curso.id ?: db.collection("cursos").document().id
        db.collection("cursos")
            .document(id)
            .set(curso.copy(id = id)) // Guardamos el curso asegurando que el id quede dentro del documento.
            .await()
    }

    // Obtiene todos los cursos. Mapeamos cada doc a nuestro modelo y copiamos el id del doc.
    suspend fun getCursos(): List<Curso> {
        val snap = db.collection("cursos")
            .whereEqualTo("publicado", true)
            .get()
            .await()

        return snap.documents.mapNotNull {
            it.toObject(Curso::class.java)?.copy(id = it.id)
        }
    }
    suspend fun upsertUsuario(usuario: Usuario) {
        val id = usuario.uid ?: return

        val docRef = db.collection("Usuarios").document(id)
        val snapshot = docRef.get().await()

        if (snapshot.exists()) {
            docRef.update(
                mapOf(
                    "nombres" to usuario.nombres,
                    "email" to usuario.email,
                    "fotoPerfil" to usuario.imagen,
                    "ultimoAcceso" to System.currentTimeMillis()
                )
            ).await()
        } else {
            docRef.set(
                usuario.copy(rol = usuario.rol.ifEmpty { "estudiante" })
            ).await()
        }
    }

    // Busca un usuario por uid. OJO: esta lectura va a la colección raíz "Usuarios".
    // Si escribes en la ruta anidada de arriba, no lo verás aquí (ajusta la ruta si hace falta).
    suspend fun getUsuario(uid: String): Usuario? {
        val doc = db.collection("Usuarios") // ✅ Lectura en raíz (no en edutech/Usuarios/Usuarios)
            .document(uid)
            .get()
            .await()

        return doc.toObject(Usuario::class.java)
    }

    // Metadatos sencillos para saber si ya “sembraste” datos iniciales en la BD.
    private const val META_DOC = "meta"
    private const val SEEDED_FIELD = "seeded"

    // ¿Ya hicimos el seed inicial? (evita repetir inserts de demo)
    suspend fun isSeeded(): Boolean {
        val doc = db.collection("edutech").document(META_DOC).get().await()
        return doc.getBoolean(SEEDED_FIELD) == true
    }

    // Marca que el seed ya se ejecutó.
    suspend fun markSeeded() {
        db.collection("edutech").document(META_DOC)
            .set(mapOf(SEEDED_FIELD to true))
            .await()
    }
}
