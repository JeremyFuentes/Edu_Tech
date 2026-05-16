package sv.edu.edutech.ui.admin

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import sv.edu.edutech.databinding.ActivityEditarCursoBinding

class EditarCursoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditarCursoBinding
    private val db = FirebaseFirestore.getInstance()
    private val cursosMap = mutableMapOf<String, String>()
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditarCursoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        title = "Editar curso"

        // Inicializamos adaptador vacío para evitar errores
        adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, mutableListOf())
        binding.autoCurso.setAdapter(adapter)

        cargarCursos()

        // Forzamos a mostrar dropdown al hacer clic
        binding.autoCurso.setOnClickListener {
            if (adapter.count > 0) {
                binding.autoCurso.showDropDown()
            } else {
                Toast.makeText(this, "Cargando cursos...", Toast.LENGTH_SHORT).show()
            }
        }

        // Al seleccionar un curso
        binding.autoCurso.setOnItemClickListener { _, _, position, _ ->
            val nombreCurso = adapter.getItem(position)
            val id = cursosMap[nombreCurso]
            if (id != null) abrirEditorCurso(id)
        }

        // Botón Editar (redundante por si el usuario no toca directamente la lista)
        binding.btnEditar.setOnClickListener {
            val nombreCurso = binding.autoCurso.text.toString()
            val id = cursosMap[nombreCurso]
            if (id != null) abrirEditorCurso(id)
            else Toast.makeText(this, "Selecciona un curso válido", Toast.LENGTH_SHORT).show()
        }

        binding.btnCancelar.setOnClickListener { finish() }
    }

    private fun cargarCursos() {
        db.collection("cursos")
            .get()
            .addOnSuccessListener { result ->
                val nombres = mutableListOf<String>()
                cursosMap.clear()

                for (doc in result) {
                    val nombre = doc.getString("titulo") ?: "Sin título"
                    nombres.add(nombre)
                    cursosMap[nombre] = doc.id
                }

                // Actualizamos adaptador con los nombres obtenidos
                adapter.clear()
                adapter.addAll(nombres)
                adapter.notifyDataSetChanged()

                // Mostramos lista automáticamente si solo hay pocos cursos
                if (nombres.isNotEmpty()) binding.autoCurso.showDropDown()
            }
            .addOnFailureListener {
                Toast.makeText(this, "❌ Error al cargar cursos: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun abrirEditorCurso(id: String) {
        val intent = Intent(this, AgregarCursoActivity::class.java)
        intent.putExtra("cursoId", id)
        startActivity(intent)
    }
}
