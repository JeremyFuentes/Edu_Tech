package sv.edu.edutech.Fragmentos

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import sv.edu.edutech.R
import sv.edu.edutech.models.Curso
import sv.edu.edutech.ui.cursos.CursoAdapter

// Pantalla que muestra solo los cursos en los que el usuario ya está inscrito.
class FragmentMisCursos : Fragment() {

    private lateinit var recycler: RecyclerView
    private lateinit var adapter: CursoAdapter
    private val listaCursos = mutableListOf<Curso>()

    // Acceso rápido a Auth y Firestore.
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflamos layout y configuramos el Recycler en una sola columna (lista).
        val view = inflater.inflate(R.layout.fragment_mis_cursos, container, false)
        recycler = view.findViewById(R.id.recyclerMisCursos)
        recycler.layoutManager = GridLayoutManager(requireContext(), 1)
        recycler.setHasFixedSize(true)

        // Adaptador que pinta los cursos inscritos; al tocar uno abre su detalle.
        adapter = CursoAdapter(listaCursos) { curso ->
            abrirDetalleCurso(curso)
        }
        recycler.adapter = adapter

        // Cargamos los cursos del usuario actual.
        cargarMisCursos()
        return view
    }

    // Carga las inscripciones del usuario y luego trae los cursos reales por sus IDs.
    private fun cargarMisCursos() {
        val uid = auth.currentUser?.uid ?: return

        lifecycleScope.launch {
            try {
                // 1) Leemos las inscripciones del usuario (colección "MisCursos").
                val inscripcionesSnap = db.collection("Usuarios")
                    .document(uid)
                    .collection("MisCursos")
                    .get()
                    .await()

                val idsCursos = inscripcionesSnap.documents.map { it.id }

                if (idsCursos.isEmpty()) {
                    Toast.makeText(requireContext(), "No estás inscrito en ningún curso.", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                // 2) Con esos IDs, traemos los documentos reales desde "cursos".
                val cursosSnap = db.collection("cursos")
                    .whereIn(com.google.firebase.firestore.FieldPath.documentId(), idsCursos)
                    .get()
                    .await()

                // 3) Actualizamos la lista y refrescamos la UI.
                listaCursos.clear()
                listaCursos.addAll(
                    cursosSnap.documents.mapNotNull { it.toObject(Curso::class.java)?.copy(id = it.id) }
                )
                adapter.notifyDataSetChanged()

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error al cargar cursos: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Abre el fragmento con el detalle del curso inscrito (lecciones y progreso).
    private fun abrirDetalleCurso(curso: Curso) {
        val fragment = FragmentCursoInscrito().apply {
            arguments = Bundle().apply { putParcelable("curso", curso) }
        }
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentoFL, fragment)
            .addToBackStack(null)
            .commit()
    }
}
