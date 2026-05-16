package sv.edu.edutech.Fragmentos

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import sv.edu.edutech.databinding.FragmentAdminPanelBinding
import sv.edu.edutech.databinding.FragmentPanelDocenteBinding
import sv.edu.edutech.ui.admin.AgregarCursoActivity
import sv.edu.edutech.ui.admin.AgregarLeccionActivity
import sv.edu.edutech.ui.admin.EditarCursoActivity
import sv.edu.edutech.ui.admin.EditarLeccionActivity

// Panel simple para docentes: desde aquí crean/editar cursos y lecciones.
class FragmentPanelDocente : Fragment() {

    // ViewBinding para acceder a los botones del layout sin findViewById.
    private var _binding: FragmentPanelDocenteBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflamos el layout del panel docente.
        _binding = FragmentPanelDocenteBinding.inflate(inflater, container, false)
        return binding.root
    }

    // Conectamos cada botón con su respectiva pantalla de administración.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Crea un curso desde cero.
        binding.btnNuevoCurso.setOnClickListener {
            startActivity(Intent(requireContext(), AgregarCursoActivity::class.java))
        }

        // Agrega una lección a un curso existente.
        binding.btnNuevaLeccion.setOnClickListener {
            startActivity(Intent(requireContext(), AgregarLeccionActivity::class.java))
        }

        // Abre la vista para buscar y editar cursos.
        binding.btnEditarCurso.setOnClickListener {
            startActivity(Intent(requireContext(), EditarCursoActivity::class.java))
        }

        // Abre la vista para buscar y editar lecciones.
        binding.btnEditarLeccion.setOnClickListener {
            startActivity(Intent(requireContext(), EditarLeccionActivity::class.java))
        }
    }

    // Limpieza del binding para evitar fugas de memoria.
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
