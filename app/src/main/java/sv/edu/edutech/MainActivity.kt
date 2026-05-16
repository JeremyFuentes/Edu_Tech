package sv.edu.edutech

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import sv.edu.edutech.Fragmentos.FragmentCursos
import sv.edu.edutech.Fragmentos.FragmentMisCursos
import sv.edu.edutech.Fragmentos.FragmentPanelDocente
import sv.edu.edutech.Fragmentos.FragmentPerfil
import sv.edu.edutech.databinding.ActivityMainBinding
import sv.edu.edutech.TemaApp

// Actividad principal de la app: maneja la navegación general (menú inferior)
// y carga diferentes fragmentos según el rol del usuario (estudiante o docente).
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        TemaApp.aplicarTemaGuardado(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // Ajusta la interfaz al modo “edge-to-edge”

        // Habilita la sincronización de Firestore si estaba en modo offline.
        FirebaseFirestore.getInstance().enableNetwork()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        // Si el usuario no está logueado, lo redirigimos a la pantalla de login.
        if (firebaseAuth.currentUser == null) {
            irOpcionesLogin()
            return
        }

        // Ajuste visual para que los fragmentos respeten el área segura de pantalla.
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 🔹 Consultamos el rol del usuario en Firestore (docente o estudiante)
        val uid = firebaseAuth.currentUser!!.uid
        db.collection("Usuarios").document(uid).get()
            .addOnSuccessListener { snapshot ->
                val rol = snapshot.getString("rol")?.lowercase() ?: "estudiante"

                // 🔸 Cargamos el menú de navegación según el rol obtenido
                if (rol == "docente") {
                    binding.bottomNW.menu.clear()
                    binding.bottomNW.inflateMenu(R.menu.menu_bottom_docente)
                } else {
                    binding.bottomNW.menu.clear()
                    binding.bottomNW.inflateMenu(R.menu.menu_bottom)
                }

                // Configuramos la navegación según el menú cargado
                configurarNavegacion(binding.bottomNW, rol)

                // Mostramos por defecto la vista de cursos
                verFragmentoUsuarios()
            }
            .addOnFailureListener {
                // Si falla la carga del rol, se asume “estudiante”
                Toast.makeText(this, "Error al obtener el rol del usuario", Toast.LENGTH_SHORT).show()
                binding.bottomNW.menu.clear()
                binding.bottomNW.inflateMenu(R.menu.menu_bottom)
                configurarNavegacion(binding.bottomNW, "estudiante")
                verFragmentoUsuarios()
            }

        // Verificación opcional del WebView (evita errores si no está disponible)
        try {
            val provider = android.webkit.WebView.getCurrentWebViewPackage()
            if (provider == null) {
                android.webkit.WebView.setWebContentsDebuggingEnabled(true)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ================================
    // 🔹 Configuración del menú inferior
    // ================================
    private fun configurarNavegacion(bottomNav: BottomNavigationView, rol: String) {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.item_usuarios, R.id.nav_cursos -> {
                    verFragmentoUsuarios()
                    true
                }
                R.id.item_chat, R.id.nav_mis_cursos -> {
                    verFragmentoMisCursos()
                    true
                }
                R.id.item_admin -> {
                    // Solo los docentes pueden acceder al panel de administración.
                    if (rol == "docente") {
                        verFragmentoPanelDocente()
                    } else {
                        Toast.makeText(this, "Acceso exclusivo para docentes", Toast.LENGTH_SHORT).show()
                    }
                    true
                }
                R.id.item_perfil, R.id.nav_perfil -> {
                    verFragmentoPerfil()
                    true
                }
                else -> false
            }
        }
    }

    // ================================
    // 🔹 Funciones auxiliares
    // ================================

    // Redirige a la pantalla de login si no hay sesión activa.
    private fun irOpcionesLogin() {
        startActivity(Intent(applicationContext, OpcionesLoginActivity::class.java))
        finish()
    }

    // Carga el fragmento del perfil del usuario.
    private fun verFragmentoPerfil() {
        binding.tvTitulo.text = "Perfil"
        val fragment = FragmentPerfil()
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentoFL.id, fragment, "FragmentPerfil")
            .commit()
    }

    // Carga el fragmento que muestra la lista general de cursos.
    private fun verFragmentoUsuarios() {
        binding.tvTitulo.text = "Cursos"
        val fragment = FragmentCursos()
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentoFL.id, fragment, "FragmentCursos")
            .commit()
    }

    // Carga el fragmento con los cursos en los que el usuario está inscrito.
    private fun verFragmentoMisCursos() {
        binding.tvTitulo.text = "Mis Cursos"
        val fragment = FragmentMisCursos()
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentoFL.id, fragment, "FragmentMisCursos")
            .commit()
    }

    // Carga el panel de administración disponible solo para docentes.
    private fun verFragmentoPanelDocente() {
        binding.tvTitulo.text = "Panel Docente"
        val fragment = FragmentPanelDocente()
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentoFL.id, fragment, "FragmentPanelDocente")
            .commit()
    }
}
