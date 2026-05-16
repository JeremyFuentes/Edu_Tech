package sv.edu.edutech.Fragmentos

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import sv.edu.edutech.R
import sv.edu.edutech.databinding.FragmentCursoInscritoBinding
import sv.edu.edutech.models.Curso
import sv.edu.edutech.models.Leccion
import sv.edu.edutech.ui.cursos.LeccionAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import sv.edu.edutech.DiplomaActivity

// Fragmento que muestra la información de un curso en el que el usuario está inscrito.
// Aquí se muestran los detalles del curso y el progreso en las lecciones.
class FragmentCursoInscrito : Fragment() {

    // ViewBinding para acceder a los elementos del layout sin findViewById.
    private var _binding: FragmentCursoInscritoBinding? = null
    private val binding get() = _binding!!

    // Curso actual que se está mostrando.
    private var curso: Curso? = null

    // Adaptador para mostrar la lista de lecciones.
    private lateinit var leccionAdapter: LeccionAdapter

    // Referencia a Firestore para cargar datos.
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflamos el layout con el binding.
        _binding = FragmentCursoInscritoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Recuperamos el curso enviado como argumento desde otro fragmento.
        curso = arguments?.getParcelable("curso")

        // Si hay curso, mostramos sus datos básicos en pantalla.
        curso?.let { mostrarDetalles(it) }

        // Configuramos el adaptador que manejará la lista de lecciones.
        // Al hacer clic en una lección, abrimos su detalle.
        leccionAdapter = LeccionAdapter(mutableListOf()) { leccion ->
            val frag = FragmentLeccionDetalle().apply {
                arguments = Bundle().apply {
                    putParcelable("leccion", leccion)   // Lección seleccionada.
                    putString("cursoId", curso?.id)     // Por si el documento no trae idCurso.
                }
            }

            // Reemplazamos el fragmento actual por el detalle de la lección.
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentoFL, frag)
                .addToBackStack(null)
                .commit()
        }

        // Configuramos el RecyclerView con diseño vertical.
        binding.recyclerLecciones.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerLecciones.adapter = leccionAdapter
        binding.recyclerLecciones.isNestedScrollingEnabled = false

        // Cargamos las lecciones del curso actual.
        curso?.id?.let { cargarLecciones(it) }
    }

    // Muestra la información general del curso: título, descripción, docente y portada.
    private fun mostrarDetalles(curso: Curso) {
        binding.tvTituloCurso.text = curso.titulo
        binding.tvDescripcionCurso.text = curso.descripcion
        binding.tvDocente.text = "Docente: ${curso.docenteId}"

        // Cargamos la imagen del curso con Glide, usando una imagen por defecto si falla.
        Glide.with(this)
            .load(curso.portadaUrl)
            .placeholder(R.drawable.bg_card_blanca)
            .into(binding.imgPortadaCurso)
    }

    // Carga todas las lecciones del curso y calcula el progreso del usuario.
    private fun cargarLecciones(cursoId: String) {
        lifecycleScope.launch {
            try {
                val user = FirebaseAuth.getInstance().currentUser ?: return@launch

                // Obtenemos todas las lecciones del curso.
                val snapshotLecciones = db.collection("cursos")
                    .document(cursoId)
                    .collection("Lecciones")
                    .get()
                    .await()

                val lecciones = snapshotLecciones.documents.mapNotNull { doc ->
                    val publicado = doc.getBoolean("publicado") ?: true

                    if (publicado) {
                        doc.toObject(Leccion::class.java)?.copy(id = doc.id)
                    } else {
                        null
                    }
                }

                // Consultamos el progreso del usuario (qué lecciones completó).
                val snapshotProgreso = db.collection("Usuarios")
                    .document(user.uid)
                    .collection("ProgresoCursos")
                    .document(cursoId)
                    .collection("Lecciones")
                    .get()
                    .await()

                // Creamos un mapa con el estado de cada lección (realizada o no).
                val progresoMap = snapshotProgreso.documents.associate {
                    it.id to (it.getBoolean("realizado") ?: false)
                }

                // Marcamos cada lección según si el usuario la completó.
                val leccionesActualizadas = lecciones.map {
                    it.copy(realizado = progresoMap[it.id] == true)
                }

                // Calculamos el porcentaje de progreso total.
                val total = lecciones.size
                val completadas = leccionesActualizadas.count { it.realizado }
                val progreso = if (total > 0) (completadas * 100 / total) else 0

                // Actualizamos la interfaz con el progreso del curso.
                binding.tvProgresoCurso.text = "Progreso: $progreso%"
                binding.progressBarCurso.progress = progreso

                // Mostramos el botón de diploma solo si el curso está completado al 100%.
                if (progreso >= 100) {
                    binding.btnVerDiploma.visibility = View.VISIBLE
                } else {
                    binding.btnVerDiploma.visibility = View.GONE
                }

                // Acción del botón (por ahora solo muestra un mensaje).
                binding.btnVerDiploma.setOnClickListener {
                    lifecycleScope.launch {
                        val nombreUsuario = obtenerNombreUsuario(user.uid)
                        val nombreCurso = curso?.titulo ?: "Curso completado"

                        registrarDiplomaEmitido(
                            uid = user.uid,
                            cursoId = cursoId,
                            nombreUsuario = nombreUsuario,
                            nombreCurso = nombreCurso
                        )

                        val intent = Intent(requireContext(), DiplomaActivity::class.java)
                        intent.putExtra("nombreUsuario", nombreUsuario)
                        intent.putExtra("nombreCurso", nombreCurso)
                        intent.putExtra("cursoId", cursoId)
                        startActivity(intent)
                    }
                }

                // Finalmente, mostramos las lecciones en el RecyclerView.
                leccionAdapter.submit(leccionesActualizadas)

                Toast.makeText(
                    requireContext(),
                    "Mostrando ${leccionesActualizadas.size} lecciones",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error al cargar lecciones: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private suspend fun registrarDiplomaEmitido(
        uid: String,
        cursoId: String,
        nombreUsuario: String,
        nombreCurso: String
    ) {
        val diploma = hashMapOf(
            "cursoId" to cursoId,
            "nombreCurso" to nombreCurso,
            "nombreUsuario" to nombreUsuario,
            "fechaEmision" to System.currentTimeMillis(),
            "estado" to "emitido"
        )

        db.collection("Usuarios")
            .document(uid)
            .collection("diplomas")
            .document(cursoId)
            .set(diploma)
            .await()
    }

    private suspend fun obtenerNombreUsuario(uid: String): String {
        return try {
            val doc = db.collection("Usuarios")
                .document(uid)
                .get()
                .await()

            doc.getString("nombres")
                ?: FirebaseAuth.getInstance().currentUser?.displayName
                ?: FirebaseAuth.getInstance().currentUser?.email
                ?: "Estudiante"
        } catch (e: Exception) {
            FirebaseAuth.getInstance().currentUser?.displayName
                ?: FirebaseAuth.getInstance().currentUser?.email
                ?: "Estudiante"
        }
    }

    // Listener para futuras actualizaciones en tiempo real (por si lo implementas luego).
    private var leccionesListener: ListenerRegistration? = null

    // Limpiamos el binding y removemos el listener al destruir la vista.
    override fun onDestroyView() {
        super.onDestroyView()
        leccionesListener?.remove()
        _binding = null
    }
}
