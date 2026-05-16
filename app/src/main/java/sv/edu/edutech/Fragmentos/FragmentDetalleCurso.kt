package sv.edu.edutech.Fragmentos

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import sv.edu.edutech.R
import sv.edu.edutech.databinding.FragmentDetalleCursoBinding
import sv.edu.edutech.models.Curso

// Este fragmento muestra los detalles completos de un curso seleccionado,
// y permite al usuario inscribirse o acceder directamente si ya está inscrito.
class FragmentDetalleCurso : Fragment() {

    // ViewBinding para manejar el layout sin usar findViewById.
    private var _binding: FragmentDetalleCursoBinding? = null
    private val binding get() = _binding!!

    // Curso seleccionado que llega desde el listado.
    private var curso: Curso? = null

    // Accesos rápidos a Firebase Firestore y Auth.
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflamos el layout del fragmento.
        _binding = FragmentDetalleCursoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Recuperamos el curso pasado por argumento.
        curso = arguments?.getParcelable("curso")

        // Mostramos los datos del curso (imagen, título, descripción, etc.).
        curso?.let { mostrarDetalles(it) }

        // Verificamos si el usuario ya está inscrito en el curso.
        verificarInscripcion()

        // Botón para inscribirse al curso.
        binding.btnInscribirme.setOnClickListener {
            curso?.let { inscribirseEnCurso(it) }
        }

        // Botón para acceder al contenido del curso si ya está inscrito.
        binding.btnIrAlCurso.setOnClickListener {
            irAlCurso()
        }
    }

    // Muestra los detalles del curso en la interfaz.
    private fun mostrarDetalles(curso: Curso) {
        binding.tvTituloCurso.text = curso.titulo
        binding.tvDescripcionCurso.text = curso.descripcion
        binding.tvDocente.text = "Docente: ${curso.docenteId}"
        binding.ratingBar.rating = curso.rating

        // Cargamos la imagen de portada con Glide, usando una imagen por defecto si no hay URL.
        Glide.with(this)
            .load(curso.portadaUrl.ifEmpty { R.drawable.bg_card_blanca })
            .placeholder(R.drawable.bg_card_blanca)
            .into(binding.imgPortadaCurso)
    }

    // Comprueba si el usuario ya está inscrito en el curso.
    private fun verificarInscripcion() {
        val uid = auth.currentUser?.uid ?: return

        lifecycleScope.launch {
            try {
                val docSnap = db.collection("Usuarios")
                    .document(uid)
                    .collection("MisCursos")
                    .document(curso?.id ?: return@launch)
                    .get()
                    .await()

                // Si ya está inscrito, mostramos solo el botón de “Ir al curso”.
                if (docSnap.exists() && docSnap.getBoolean("inscrito") == true) {
                    binding.btnInscribirme.visibility = View.GONE
                    binding.btnIrAlCurso.visibility = View.VISIBLE
                } else {
                    // Si no está inscrito, mostramos el botón para inscribirse.
                    binding.btnInscribirme.visibility = View.VISIBLE
                    binding.btnIrAlCurso.visibility = View.GONE
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error al verificar inscripción: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Guarda la inscripción del usuario al curso en Firestore.
    private fun inscribirseEnCurso(curso: Curso) {
        val uid = auth.currentUser?.uid ?: run {
            Toast.makeText(requireContext(), "Debes iniciar sesión", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val doc = db.collection("Usuarios")
                .document(uid)
                .collection("MisCursos")
                .document(curso.id ?: return@launch)

            // Datos que se guardan en la inscripción.
            val data = mapOf(
                "inscrito" to true,
                "fecha" to System.currentTimeMillis(),
                "titulo" to curso.titulo,
                "docente" to curso.docenteId
            )

            // Guardamos la inscripción y actualizamos la interfaz según el resultado.
            doc.set(data)
                .addOnSuccessListener {
                    Toast.makeText(requireContext(), "✅ Inscripción exitosa", Toast.LENGTH_SHORT).show()
                    binding.btnInscribirme.visibility = View.GONE
                    binding.btnIrAlCurso.visibility = View.VISIBLE
                }
                .addOnFailureListener {
                    Toast.makeText(requireContext(), "❌ Error al inscribirse: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    // Abre el fragmento del curso inscrito, mostrando sus lecciones y progreso.
    private fun irAlCurso() {
        curso?.let {
            val frag = FragmentCursoInscrito().apply {
                arguments = Bundle().apply { putParcelable("curso", it) }
            }

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentoFL, frag)
                .addToBackStack(null)
                .commit()
        } ?: Toast.makeText(requireContext(), "Error al abrir el curso", Toast.LENGTH_SHORT).show()
    }

    // Limpieza del binding al destruir la vista (evita fugas de memoria).
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
