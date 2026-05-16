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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import sv.edu.edutech.DiplomaActivity
import sv.edu.edutech.databinding.FragmentMisDiplomasBinding
import sv.edu.edutech.models.Diploma
import sv.edu.edutech.ui.cursos.DiplomaAdapter

class FragmentMisDiplomas : Fragment() {

    private var _binding: FragmentMisDiplomasBinding? = null
    private val binding get() = _binding!!

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var diplomaAdapter: DiplomaAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMisDiplomasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        diplomaAdapter = DiplomaAdapter(mutableListOf()) { diploma ->
            abrirDiploma(diploma)
        }

        binding.recyclerDiplomas.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerDiplomas.adapter = diplomaAdapter

        cargarDiplomas()
    }

    private fun cargarDiplomas() {
        lifecycleScope.launch {
            try {
                val user = auth.currentUser

                if (user == null) {
                    Toast.makeText(requireContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val snapshot = db.collection("Usuarios")
                    .document(user.uid)
                    .collection("diplomas")
                    .get()
                    .await()

                val diplomas = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Diploma::class.java)?.copy(
                        cursoId = doc.getString("cursoId") ?: doc.id
                    )
                }.sortedByDescending {
                    it.fechaEmision
                }

                if (diplomas.isEmpty()) {
                    binding.tvSinDiplomas.visibility = View.VISIBLE
                    binding.recyclerDiplomas.visibility = View.GONE
                } else {
                    binding.tvSinDiplomas.visibility = View.GONE
                    binding.recyclerDiplomas.visibility = View.VISIBLE
                    diplomaAdapter.submitList(diplomas)
                }

            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Error al cargar diplomas: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun abrirDiploma(diploma: Diploma) {
        val intent = Intent(requireContext(), DiplomaActivity::class.java)
        intent.putExtra("nombreUsuario", diploma.nombreUsuario)
        intent.putExtra("nombreCurso", diploma.nombreCurso)
        intent.putExtra("cursoId", diploma.cursoId)
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}