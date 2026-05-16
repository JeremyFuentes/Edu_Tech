package sv.edu.edutech.ui.admin

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import sv.edu.edutech.databinding.ActivityEditarLeccionBinding

class EditarLeccionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditarLeccionBinding
    private val db = FirebaseFirestore.getInstance()

    private val cursosMap = mutableMapOf<String, String>()
    private val leccionesMap = mutableMapOf<String, String>()

    private lateinit var cursosAdapter: ArrayAdapter<String>
    private lateinit var leccionesAdapter: ArrayAdapter<String>

    private var cursoSeleccionadoId: String? = null
    private var leccionSeleccionadaId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditarLeccionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        title = "Editar lección"

        cursosAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            mutableListOf()
        )

        leccionesAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            mutableListOf()
        )

        binding.autoCurso.setAdapter(cursosAdapter)
        binding.autoLeccion.setAdapter(leccionesAdapter)

        binding.autoCurso.threshold = 0
        binding.autoLeccion.threshold = 0

        cargarCursos()

        binding.autoCurso.setOnClickListener {
            if (cursosAdapter.count > 0) {
                binding.autoCurso.showDropDown()
            } else {
                Toast.makeText(this, "Cargando cursos...", Toast.LENGTH_SHORT).show()
            }
        }

        binding.autoLeccion.setOnClickListener {
            if (leccionesAdapter.count > 0) {
                binding.autoLeccion.showDropDown()
            } else {
                Toast.makeText(this, "Selecciona un curso primero", Toast.LENGTH_SHORT).show()
            }
        }

        binding.autoCurso.setOnItemClickListener { _, _, position, _ ->
            val nombreCurso = cursosAdapter.getItem(position)

            cursoSeleccionadoId = cursosMap[nombreCurso]
            leccionSeleccionadaId = null

            binding.autoLeccion.setText("", false)
            leccionesMap.clear()
            leccionesAdapter.clear()
            leccionesAdapter.notifyDataSetChanged()

            val cursoId = cursoSeleccionadoId

            if (cursoId != null) {
                cargarLecciones(cursoId)
            } else {
                Toast.makeText(this, "No se pudo obtener el curso seleccionado", Toast.LENGTH_SHORT).show()
            }
        }

        binding.autoLeccion.setOnItemClickListener { _, _, position, _ ->
            val nombreLeccion = leccionesAdapter.getItem(position)
            leccionSeleccionadaId = leccionesMap[nombreLeccion]
        }

        binding.btnEditarLeccion.setOnClickListener {
            val cursoId = cursoSeleccionadoId
            val leccionId = leccionSeleccionadaId
                ?: leccionesMap[binding.autoLeccion.text.toString()]

            if (cursoId != null && leccionId != null) {
                abrirEditorLeccion(cursoId, leccionId)
            } else {
                Toast.makeText(this, "Selecciona una lección válida", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnCancelarLeccion.setOnClickListener {
            finish()
        }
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

                cursosAdapter.clear()
                cursosAdapter.addAll(nombres)
                cursosAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Error al cargar cursos: ${it.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun cargarLecciones(cursoId: String) {
        Toast.makeText(this, "Cargando lecciones...", Toast.LENGTH_SHORT).show()

        db.collection("cursos")
            .document(cursoId)
            .collection("Lecciones")
            .get()
            .addOnSuccessListener { result ->
                val nombres = mutableListOf<String>()
                leccionesMap.clear()

                for (doc in result) {
                    val titulo = doc.getString("titulo") ?: "Sin título"
                    nombres.add(titulo)
                    leccionesMap[titulo] = doc.id
                }

                leccionesAdapter.clear()
                leccionesAdapter.addAll(nombres)
                leccionesAdapter.notifyDataSetChanged()

                binding.autoLeccion.setText("", false)
                leccionSeleccionadaId = null

                if (nombres.isEmpty()) {
                    Toast.makeText(this, "Este curso no tiene lecciones", Toast.LENGTH_SHORT).show()
                } else {
                    binding.autoLeccion.requestFocus()
                    binding.autoLeccion.post {
                        binding.autoLeccion.showDropDown()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Error al cargar lecciones: ${it.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun abrirEditorLeccion(cursoId: String, leccionId: String) {
        val intent = Intent(this, AgregarLeccionActivity::class.java)
        intent.putExtra("cursoId", cursoId)
        intent.putExtra("leccionId", leccionId)
        startActivity(intent)
    }
}