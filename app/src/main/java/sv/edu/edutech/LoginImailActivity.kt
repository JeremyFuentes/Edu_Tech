package sv.edu.edutech

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.util.Patterns
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import sv.edu.edutech.databinding.ActivityLoginImailBinding

class LoginImailActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var progressDialog: ProgressDialog
    private lateinit var binding: ActivityLoginImailBinding

    private val TAG = "LoginImailActivity"

    private var email = ""
    private var password = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginImailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        enableEdgeToEdge()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        progressDialog = ProgressDialog(this).apply {
            setTitle("Espere por favor")
            setCanceledOnTouchOutside(false)
        }

        binding.tvErrorLogin.visibility = View.GONE

        configurarOcultarErrorAlEscribir()

        binding.btnIngresar.setOnClickListener {
            ocultarErrorLogin()
            validarInformacion()
        }

        binding.tvRegistrame.setOnClickListener {
            startActivity(Intent(applicationContext, RegistroEmailActivity::class.java))
        }
    }

    private fun configurarOcultarErrorAlEscribir() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                ocultarErrorLogin()
            }

            override fun afterTextChanged(s: Editable?) {}
        }

        binding.etEmail.addTextChangedListener(watcher)
        binding.etPassword.addTextChangedListener(watcher)
    }

    private fun validarInformacion() {
        email = binding.etEmail.text.toString().trim()
        password = binding.etPassword.text.toString().trim()

        when {
            email.isEmpty() -> {
                binding.etEmail.error = "Ingresar un email"
                mostrarErrorLogin("Debes ingresar tu correo electrónico.")
            }

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                binding.etEmail.error = "Email no válido"
                mostrarErrorLogin("Ingresa un correo electrónico válido.")
            }

            password.isEmpty() -> {
                binding.etPassword.error = "Ingrese una contraseña"
                mostrarErrorLogin("Debes ingresar tu contraseña.")
            }

            else -> {
                logearUsuario()
            }
        }
    }

    private fun logearUsuario() {
        progressDialog.setMessage("Ingresando...")
        progressDialog.show()

        firebaseAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                progressDialog.dismiss()

                if (task.isSuccessful) {
                    val uid = firebaseAuth.currentUser?.uid
                    Log.d(TAG, "Inicio de sesión exitoso: $uid")

                    ocultarErrorLogin()

                    uid?.let {
                        firestore.collection("Usuarios")
                            .document(it)
                            .update("estado", "Online")
                            .addOnFailureListener { e ->
                                Log.w(TAG, "No se pudo actualizar estado: ${e.message}")
                            }
                    }

                    startActivity(Intent(this, MainActivity::class.java))
                    finishAffinity()

                } else {
                    val msg = task.exception?.message ?: "Error desconocido"
                    Log.w(TAG, "Error al iniciar sesión: $msg")

                    mostrarErrorLogin(
                        "Credenciales incorrectas. Verifica tu correo y contraseña."
                    )
                }
            }
    }

    private fun mostrarErrorLogin(mensaje: String) {
        binding.tvErrorLogin.text = mensaje
        binding.tvErrorLogin.visibility = View.VISIBLE
    }

    private fun ocultarErrorLogin() {
        binding.tvErrorLogin.visibility = View.GONE
    }
}