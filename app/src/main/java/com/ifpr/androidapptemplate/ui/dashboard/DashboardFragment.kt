package com.ifpr.androidapptemplate.ui.dashboard

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.StorageReference
import com.ifpr.androidapptemplate.R
import com.ifpr.androidapptemplate.baseclasses.Item

class DashboardFragment : Fragment() {

    private lateinit var enderecoEditText: EditText
    private lateinit var produtoDescricaoEditText: EditText
    private lateinit var produtoNomeEditText: EditText
    private lateinit var produtoQuantidadeEditText: EditText
    private lateinit var produtoValorUnitarioEditText: EditText
    private lateinit var itemImageView: ImageView
    private var imageUri: Uri? = null


    private lateinit var salvarButton: Button
    private lateinit var selectImageButton: Button
    private lateinit var databaseReference: DatabaseReference
    private lateinit var auth: FirebaseAuth

    companion object {
        private const val PICK_IMAGE_REQUEST = 1
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val dashboardViewModel = ViewModelProvider(this).get(DashboardViewModel::class.java)

        val view = inflater.inflate(R.layout.fragment_dashboard, container, false)
        
        val textView: TextView = view.findViewById(R.id.text_dashboard)
        dashboardViewModel.text.observe(viewLifecycleOwner) {
            textView.text = it
        }
        
        itemImageView = view.findViewById(R.id.image_item)
        salvarButton = view.findViewById(R.id.salvarItemButton)
        selectImageButton = view.findViewById(R.id.button_select_image)
        enderecoEditText = view.findViewById(R.id.enderecoItemEditText)
        produtoDescricaoEditText = view.findViewById(R.id.produtoDescricaoEditText)
        produtoNomeEditText = view.findViewById(R.id.produtoNomeEditText)
        produtoQuantidadeEditText = view.findViewById(R.id.produtoQuantidadeEditText)
        produtoValorUnitarioEditText = view.findViewById(R.id.produtoValorUnitarioEditText)

        auth = FirebaseAuth.getInstance()

        selectImageButton.setOnClickListener {
            openFileChooser()
        }

        salvarButton.setOnClickListener {
            salvarItem()
        }

        return view
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }

    private fun openFileChooser() {
        val intent = Intent()
        intent.type = "image/*"
        intent.action = Intent.ACTION_GET_CONTENT
        startActivityForResult(intent, PICK_IMAGE_REQUEST)
    }

    private fun salvarItem() {
        val endereco = enderecoEditText.text.toString().trim()
        val descricaoProduto = produtoDescricaoEditText.text.toString().trim()
        val nomeProduto = produtoNomeEditText.text.toString().trim()
        val quantidadeProdutoTexto = produtoQuantidadeEditText.text.toString().trim()
        val quantidadeProduto = quantidadeProdutoTexto.toIntOrNull()
        val valorUnitarioTexto = produtoValorUnitarioEditText.text.toString().trim()
        val valorUnitario = valorUnitarioTexto.toDoubleOrNull()

        if (endereco.isEmpty()
            || descricaoProduto.isEmpty()
            || nomeProduto.isEmpty()
            || quantidadeProduto == null
            || quantidadeProduto <= 0
            || imageUri == null
        ) {
            Toast.makeText(context, "Por favor, preencha todos os campos obrigatórios", Toast.LENGTH_SHORT)
                .show()
            return
        }
        uploadImageToFirestore(
            endereco,
            descricaoProduto,
            nomeProduto,
            quantidadeProduto,
            valorUnitario
        )
    }


    private fun uploadImageToFirestore(
        endereco: String,
        descricaoProduto: String,
        nomeProduto: String,
        quantidadeProduto: Int,
        valorUnitario: Double?
    ) {
        if (imageUri != null) {
            val inputStream = context?.contentResolver?.openInputStream(imageUri!!)
            val bytes = inputStream?.readBytes()
            inputStream?.close()

            if (bytes != null) {
                val base64Image = Base64.encodeToString(bytes, Base64.DEFAULT)

                val item = Item(
                    endereco = endereco,
                    base64Image = base64Image,
                    descricaoProduto = descricaoProduto,
                    nomeProduto = nomeProduto,
                    quantidadeProduto = quantidadeProduto,
                    valorUnitario = valorUnitario
                )

                saveItemIntoDatabase(item)
            }
        }
    }



    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK
            && data != null && data.data != null
        ) {
            imageUri = data.data
            Glide.with(this).load(imageUri).into(itemImageView)
        }
    }

    private fun saveItemIntoDatabase(item: Item) {
        //TODO("Altere a raiz que sera criada no seu banco de dados do realtime database.
        // Renomeie a raiz itens")
        databaseReference = FirebaseDatabase.getInstance().getReference("itens")

        // Cria uma chave unica para o novo item
        val itemId = databaseReference.push().key
        if (itemId != null) {
            databaseReference.child(auth.uid.toString()).child(itemId).setValue(item)
                .addOnSuccessListener {
                    Toast.makeText(context, "Item cadastrado com sucesso!", Toast.LENGTH_SHORT)
                        .show()
                    requireActivity().supportFragmentManager.popBackStack()
                }.addOnFailureListener {
                    Toast.makeText(context, "Falha ao cadastrar o item", Toast.LENGTH_SHORT).show()
                }
        } else {
            Toast.makeText(context, "Erro ao gerar o ID do item", Toast.LENGTH_SHORT).show()
        }
    }
}
