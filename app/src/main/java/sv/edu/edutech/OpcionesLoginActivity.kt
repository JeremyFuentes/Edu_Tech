package sv.edu.edutech

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import sv.edu.edutech.data.FirebaseService
import sv.edu.edutech.databinding.ActivityOpcionesLoginBinding
import sv.edu.edutech.TemaApp

// Pantalla de opciones de inicio de sesión: Email/Password o Google.
// Si ya hay sesión, salta directo al Main.
class OpcionesLoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOpcionesLoginBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var googleSignInClient: GoogleSignInClient

    override fun onCreate(savedInstanceState: Bundle?) {
        TemaApp.aplicarTemaGuardado(this)

        super.onCreate(savedInstanceState)
        binding = ActivityOpcionesLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        enableEdgeToEdge()

        // Instancias de Firebase
        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseService.db // Reutilizamos la instancia centralizada

        // Preparamos Google Sign-In y validamos si ya hay sesión activa
        configurarGoogleSignIn()
        comprobarSesion()

        // Ajuste visual para respetar las barras del sistema
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Opción de login con correo/contraseña
        binding.opcionEmail.setOnClickListener {
            startActivity(Intent(applicationContext, LoginImailActivity::class.java))
        }

        // Opción de login con Google
        binding.opcionGoogle.setOnClickListener {
            iniciarSesionConGoogle()
        }
    }

    // Configura la solicitud para Google (token + email)
    private fun configurarGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    // Lanza el flujo de Google Sign-In
    private fun iniciarSesionConGoogle() {
        val signInIntent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(signInIntent)
    }

    // Resultado del intent de Google
    private val googleSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
            if (resultado.resultCode == RESULT_OK) {
                val data = resultado.data
                val task = GoogleSignIn.getSignedInAccountFromIntent(data)
                try {
                    val cuenta = task.getResult(ApiException::class.java)
                    autentificarCuentaGoogle(cuenta.idToken)
                } catch (e: Exception) {
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Inicio cancelado", Toast.LENGTH_SHORT).show()
            }
        }

    // Intercambia el idToken por credenciales de Firebase y asegura el perfil en Firestore
    private fun autentificarCuentaGoogle(idToken: String?) {
        if (idToken == null) {
            Toast.makeText(this, "Token de Google inválido", Toast.LENGTH_SHORT).show()
            return
        }

        val credencial = GoogleAuthProvider.getCredential(idToken, null)
        firebaseAuth.signInWithCredential(credencial)
            .addOnSuccessListener { authResult ->
                val user = authResult.user ?: run {
                    Toast.makeText(this, "Usuario inválido", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }

                val userRef = firestore.collection("Usuarios").document(user.uid)
                userRef.get()
                    .addOnSuccessListener { snapshot ->
                        val esNuevo = !snapshot.exists()

                        // Si el doc existe, conservamos campos clave; si no, ponemos defaults
                        val rol = snapshot.getString("rol") ?: "estudiante"
                        val fechaRegistro = snapshot.getLong("fechaRegistro") ?: System.currentTimeMillis()
                        val cursosInscritos = snapshot.get("cursosInscritos") ?: emptyList<String>()

                        // Datos base del perfil a actualizar/crear
                        val base = hashMapOf(
                            "uid" to user.uid,
                            "nombres" to (user.displayName ?: ""),
                            "email" to (user.email ?: ""),
                            "rol" to rol,
                            "proveedor" to "Google",
                            "estado" to "Online",
                            "fotoPerfil" to (user.photoUrl?.toString() ?: ""),
                            "cursosInscritos" to cursosInscritos
                        )

                        if (esNuevo) {
                            // Si es nuevo, fijamos fecha de registro
                            base["fechaRegistro"] = fechaRegistro
                            userRef.set(base)
                        } else {
                            // Si ya existe, no pisamos fechaRegistro: solo update
                            userRef.update(base as Map<String, Any>).addOnFailureListener {
                                // Si falló por doc borrado entre get() y update(), hacemos set() preservando fechaRegistro
                                base["fechaRegistro"] = fechaRegistro
                                userRef.set(base)
                            }
                        }
                    }
                    .addOnSuccessListener {
                        Toast.makeText(this, "Inicio de sesión exitoso", Toast.LENGTH_SHORT).show()
                        irAMain()
                    }
                    .addOnFailureListener { e ->
                        // Aunque falle el guardado, no bloqueamos el acceso
                        Toast.makeText(this, "Error al verificar/guardar usuario: ${e.message}", Toast.LENGTH_LONG).show()
                        irAMain()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al autenticar: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    // Si ya hay sesión abierta, vamos directo al Home
    private fun comprobarSesion() {
        if (firebaseAuth.currentUser != null) {
            irAMain()
        }
    }

    // Navega al Main y limpia el back stack
    private fun irAMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
