package sv.edu.edutech.Fragmentos

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import sv.edu.edutech.EditarInformacion
import sv.edu.edutech.OpcionesLoginActivity
import sv.edu.edutech.R
import sv.edu.edutech.TemaApp
import sv.edu.edutech.databinding.FragmentPerfilBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FragmentPerfil : Fragment() {

    private var _binding: FragmentPerfilBinding? = null
    private val binding get() = _binding!!

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var mContext: Context

    override fun onAttach(context: Context) {
        super.onAttach(context)
        mContext = context
    }

    private val googleLinkLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->

            val task = GoogleSignIn.getSignedInAccountFromIntent(resultado.data)

            try {
                val cuentaGoogle = task.getResult(ApiException::class.java)

                val usuarioActual = firebaseAuth.currentUser
                if (usuarioActual == null) {
                    Toast.makeText(requireContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }

                val emailActual = usuarioActual.email ?: ""
                val emailGoogle = cuentaGoogle.email ?: ""

                if (emailGoogle.isBlank()) {
                    Toast.makeText(
                        requireContext(),
                        "No se pudo obtener el correo de Google",
                        Toast.LENGTH_LONG
                    ).show()
                    return@registerForActivityResult
                }

                if (emailActual.isNotBlank() && emailActual != emailGoogle) {
                    Toast.makeText(
                        requireContext(),
                        "La cuenta de Google debe usar el mismo correo del usuario actual",
                        Toast.LENGTH_LONG
                    ).show()
                    return@registerForActivityResult
                }

                validarGoogleNoRegistradoYVincular(
                    uidActual = usuarioActual.uid,
                    emailGoogle = emailGoogle,
                    idToken = cuentaGoogle.idToken
                )

            } catch (e: ApiException) {
                Toast.makeText(
                    requireContext(),
                    "Error con Google Sign-In: ${e.statusCode}",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "No se pudo vincular Google: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPerfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        configurarTema()
        configurarGoogleSignIn()
        actualizarEstadoGoogle()
        cargarInformacion()

        binding.btnEditarInformacion.setOnClickListener {
            startActivity(Intent(requireContext(), EditarInformacion::class.java))
        }

        binding.btnMisDiplomas.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentoFL, FragmentMisDiplomas())
                .addToBackStack(null)
                .commit()
        }

        binding.btnVincularGoogle.setOnClickListener {
            vincularCuentaGoogle()
        }

        binding.btnCerrarSesion.setOnClickListener {
            firebaseAuth.signOut()

            googleSignInClient.signOut().addOnCompleteListener {
                startActivity(Intent(mContext, OpcionesLoginActivity::class.java))
                activity?.finishAffinity()
            }
        }
    }

    private fun configurarTema() {
        when (TemaApp.obtenerTema(requireContext())) {
            TemaApp.TEMA_CLARO -> binding.rbTemaClaro.isChecked = true
            TemaApp.TEMA_OSCURO -> binding.rbTemaOscuro.isChecked = true
            else -> binding.rbTemaSistema.isChecked = true
        }

        binding.rgTema.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                binding.rbTemaSistema.id -> {
                    TemaApp.guardarTema(requireContext(), TemaApp.TEMA_SISTEMA)
                }

                binding.rbTemaClaro.id -> {
                    TemaApp.guardarTema(requireContext(), TemaApp.TEMA_CLARO)
                }

                binding.rbTemaOscuro.id -> {
                    TemaApp.guardarTema(requireContext(), TemaApp.TEMA_OSCURO)
                }
            }
        }
    }

    private fun configurarGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(requireContext(), gso)
    }

    private fun vincularCuentaGoogle() {
        val usuario = firebaseAuth.currentUser

        if (usuario == null) {
            Toast.makeText(requireContext(), "Debes iniciar sesión primero", Toast.LENGTH_SHORT).show()
            return
        }

        val tieneGoogle = usuario.providerData.any {
            it.providerId == GoogleAuthProvider.PROVIDER_ID
        }

        if (tieneGoogle) {
            Toast.makeText(
                requireContext(),
                "Esta cuenta ya tiene Google vinculado",
                Toast.LENGTH_SHORT
            ).show()
            actualizarEstadoGoogle()
            return
        }

        googleSignInClient.signOut().addOnCompleteListener {
            googleLinkLauncher.launch(googleSignInClient.signInIntent)
        }
    }

    private fun validarGoogleNoRegistradoYVincular(
        uidActual: String,
        emailGoogle: String,
        idToken: String?
    ) {
        if (idToken.isNullOrBlank()) {
            Toast.makeText(requireContext(), "Token de Google inválido", Toast.LENGTH_SHORT).show()
            return
        }

        firestore.collection("Usuarios")
            .whereEqualTo("email", emailGoogle)
            .get()
            .addOnSuccessListener { snapshot ->

                val usuarioExistenteDeOtroUid = snapshot.documents.any { doc ->
                    doc.id != uidActual
                }

                if (usuarioExistenteDeOtroUid) {
                    Toast.makeText(
                        requireContext(),
                        "Esta cuenta de Google ya está registrada con otro usuario",
                        Toast.LENGTH_LONG
                    ).show()
                    return@addOnSuccessListener
                }

                val usuarioActual = firebaseAuth.currentUser

                if (usuarioActual == null) {
                    Toast.makeText(requireContext(), "La sesión expiró", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val credential = GoogleAuthProvider.getCredential(idToken, null)

                usuarioActual.linkWithCredential(credential)
                    .addOnSuccessListener {
                        actualizarDatosGoogleFirestore(
                            uidActual = uidActual,
                            emailGoogle = emailGoogle
                        )
                    }
                    .addOnFailureListener { e ->
                        if (e is FirebaseAuthUserCollisionException) {
                            Toast.makeText(
                                requireContext(),
                                "Esta cuenta de Google ya está vinculada a otro usuario",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            Toast.makeText(
                                requireContext(),
                                "Error al vincular Google: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    requireContext(),
                    "Error al validar cuenta: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun actualizarDatosGoogleFirestore(
        uidActual: String,
        emailGoogle: String
    ) {
        val usuarioActual = firebaseAuth.currentUser

        val datos = mutableMapOf<String, Any>(
            "googleVinculado" to true,
            "googleEmail" to emailGoogle,
            "proveedor" to "Email + Google"
        )

        usuarioActual?.photoUrl?.let {
            datos["fotoGoogle"] = it.toString()
        }

        firestore.collection("Usuarios")
            .document(uidActual)
            .update(datos)
            .addOnSuccessListener {
                Toast.makeText(
                    requireContext(),
                    "Cuenta de Google vinculada correctamente",
                    Toast.LENGTH_SHORT
                ).show()

                actualizarEstadoGoogle()
                cargarInformacion()
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    requireContext(),
                    "Google se vinculó, pero no se actualizó Firestore: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun actualizarEstadoGoogle() {
        val usuario = firebaseAuth.currentUser ?: return

        val tieneGoogle = usuario.providerData.any {
            it.providerId == GoogleAuthProvider.PROVIDER_ID
        }

        if (tieneGoogle) {
            binding.btnVincularGoogle.text = "Google ya está vinculado"
            binding.btnVincularGoogle.isEnabled = false
        } else {
            binding.btnVincularGoogle.text = "Vincular cuenta de Google"
            binding.btnVincularGoogle.isEnabled = true
        }
    }

    override fun onResume() {
        super.onResume()

        if (::firebaseAuth.isInitialized && ::firestore.isInitialized) {
            cargarInformacion()
            actualizarEstadoGoogle()
        }
    }

    private fun cargarInformacion() {
        val uid = firebaseAuth.currentUser?.uid ?: return

        firestore.collection("Usuarios")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                if (!isAdded || _binding == null) return@addOnSuccessListener

                if (document.exists()) {
                    val nombres = document.getString("nombres") ?: "Sin nombre"
                    val email = document.getString("email") ?: "Sin email"
                    val proveedor = document.getString("proveedor") ?: "Desconocido"
                    val fechaRegistro = document.getLong("fechaRegistro") ?: 0L
                    val fotoPerfil = document.getString("fotoPerfil") ?: ""

                    binding.tvNombres.text = nombres
                    binding.tvEmail.text = email
                    binding.tvProveedor.text = proveedor
                    binding.tvTRegistro.text = obtenerFechaLegible(fechaRegistro)

                    if (fotoPerfil.isNotEmpty()) {
                        Glide.with(binding.root)
                            .load(fotoPerfil)
                            .placeholder(R.drawable.circle)
                            .error(R.drawable.circle)
                            .into(binding.ivPerfil)
                    } else {
                        binding.ivPerfil.setImageResource(R.drawable.circle)
                    }
                }
            }
            .addOnFailureListener { e ->
                if (isAdded && _binding != null) {
                    binding.tvNombres.text = "Error al cargar datos"
                    binding.tvEmail.text = e.message ?: "Error desconocido"
                }
            }
    }

    private fun obtenerFechaLegible(timestamp: Long): String {
        return try {
            if (timestamp <= 0L) return "Desconocido"

            val fecha = Date(timestamp)
            val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            formato.format(fecha)
        } catch (e: Exception) {
            "Desconocido"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}