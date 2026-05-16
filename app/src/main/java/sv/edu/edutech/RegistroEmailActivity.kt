package sv.edu.edutech

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import sv.edu.edutech.databinding.ActivityRegistroEmailBinding

// Pantalla para registrar nuevos usuarios mediante correo y contraseña.
// Crea la cuenta en Firebase Authentication y guarda sus datos en Firestore.
class RegistroEmailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistroEmailBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var progressDialog: ProgressDialog

    // Variables para almacenar temporalmente los campos ingresados
    private var nombre = ""
    private var email = ""
    private var password = ""
    private var r_password = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistroEmailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        enableEdgeToEdge() // Ajusta la UI al modo “edge-to-edge”

        // Ajusta el contenido para que no se superponga con barras del sistema
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Inicializamos Firebase y el cuadro de progreso
        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        progressDialog = ProgressDialog(this).apply {
            setTitle("Espere por favor")
            setCanceledOnTouchOutside(false)
        }

        // Acción del botón "Registrarme"
        binding.btnRegistrarme.setOnClickListener { validarInformacion() }
    }

    // ================================
    // 🔹 Validación de los campos
    // ================================
    private fun validarInformacion() {
        nombre = binding.etNombres.text.toString().trim()
        email = binding.etEmail.text.toString().trim()
        password = binding.etPassword.text.toString().trim()
        r_password = binding.etRPassword.text.toString().trim()

        when {
            nombre.isEmpty() ->
                binding.etNombres.error = "Ingrese un nombre"
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                binding.etEmail.error = "Correo inválido"
            email.isEmpty() ->
                binding.etEmail.error = "Ingrese un correo"
            password.isEmpty() ->
                binding.etPassword.error = "Ingrese una contraseña"
            r_password.isEmpty() ->
                binding.etRPassword.error = "Repita la contraseña"
            password != r_password ->
                binding.etRPassword.error = "Las contraseñas no coinciden"
            else ->
                registrarUsuario()
        }
    }

    // ================================
    // 🔹 Registro en Firebase Authentication
    // ================================
    private fun registrarUsuario() {
        progressDialog.setMessage("Creando cuenta...")
        progressDialog.show()

        firebaseAuth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                guardarInformacionFirestore()
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    // ================================
    // 🔹 Guardar información adicional en Firestore
    // ================================
    private fun guardarInformacionFirestore() {
        val uid = firebaseAuth.uid ?: return
        val tiempoR = System.currentTimeMillis()

        // Estructura base del documento de usuario
        val datosUsuarios = hashMapOf(
            "uid" to uid,
            "nombres" to nombre,
            "email" to email,
            "fechaRegistro" to tiempoR,
            "proveedor" to "Email",
            "estado" to "Online",
            "rol" to "estudiante",             // Todos comienzan como estudiantes
            "fotoPerfil" to "",                // Vacío por defecto
            "cursosInscritos" to emptyList<String>()
        )

        firestore.collection("Usuarios")
            .document(uid)
            .set(datosUsuarios)
            .addOnSuccessListener {
                progressDialog.dismiss()
                Toast.makeText(this, "Cuenta creada correctamente", Toast.LENGTH_SHORT).show()

                // Redirige al MainActivity y limpia el historial de pantallas previas
                startActivity(Intent(applicationContext, MainActivity::class.java))
                finishAffinity()
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
