package sv.edu.edutech.Fragmentos

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import sv.edu.edutech.R
import sv.edu.edutech.data.FirebaseService
import sv.edu.edutech.models.Curso
import sv.edu.edutech.ui.cursos.CursoAdapter

// Pantalla que muestra el catálogo de cursos y permite buscarlos por texto.
class FragmentCursos : Fragment() {

    private lateinit var recycler: RecyclerView
    private lateinit var adapter: CursoAdapter
    private lateinit var etBuscar: TextInputEditText
    private lateinit var tvResultados: TextView

    // Lista completa y lista filtrada que ve el usuario.
    private val listaCursos = mutableListOf<Curso>()
    private val listaFiltrada = mutableListOf<Curso>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflamos el layout y conectamos los componentes de la vista.
        val view = inflater.inflate(R.layout.fragment_cursos, container, false)

        recycler = view.findViewById(R.id.recyclerCursos)
        etBuscar = view.findViewById(R.id.etBuscar)
        tvResultados = view.findViewById(R.id.tvResultados)

        // Configuramos el grid según spans definidos en resources (soporta responsive).
        val span = resources.getInteger(R.integer.cursos_span_count)
        recycler.layoutManager = GridLayoutManager(requireContext(), span)
        recycler.setHasFixedSize(true)

        // Adaptador con callback: al tocar un curso, navegamos al detalle.
        adapter = CursoAdapter(listaFiltrada) { curso ->
            val fragment = FragmentDetalleCurso().apply {
                arguments = Bundle().apply { putParcelable("curso", curso) }
            }
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentoFL, fragment)
                .addToBackStack(null)
                .commit()
        }
        recycler.adapter = adapter

        // Cargamos los cursos desde Firestore (a través del servicio).
        cargarCursos()

        // Búsqueda en tiempo real: cada cambio de texto filtra la lista.
        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filtrarCursos(s?.toString()?.trim().orEmpty())
            }
        })

        return view
    }

    // Carga todos los cursos y sincroniza la UI.
    private fun cargarCursos() {
        lifecycleScope.launch {
            try {
                val cursos = FirebaseService.getCursos()
                // Actualizamos listas base y filtrada.
                listaCursos.clear()
                listaCursos.addAll(cursos)
                listaFiltrada.clear()
                listaFiltrada.addAll(cursos)
                adapter.notifyDataSetChanged()
                actualizarResultados()
            } catch (e: Exception) {
                // Mostramos el error solo si el fragmento sigue montado (evita crasheos).
                if (e.message?.contains("Job was cancelled") == false && isAdded) {
                    Toast.makeText(requireContext(), "Error al cargar: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Filtra por título o por nombre de docente (búsqueda simple pero útil).
    private fun filtrarCursos(query: String) {
        listaFiltrada.clear()
        if (query.isEmpty()) {
            listaFiltrada.addAll(listaCursos)
        } else {
            listaFiltrada.addAll(
                listaCursos.filter {
                    it.titulo.contains(query, ignoreCase = true) ||
                            it.docenteId.contains(query, ignoreCase = true)
                }
            )
        }
        adapter.notifyDataSetChanged()
        actualizarResultados()
    }

    // Actualiza el contador de resultados para dar feedback inmediato al usuario.
    private fun actualizarResultados() {
        tvResultados.text = if (listaFiltrada.isEmpty()) {
            "Sin resultados 😕"
        } else {
            "Resultados: ${listaFiltrada.size}"
        }
    }
}
