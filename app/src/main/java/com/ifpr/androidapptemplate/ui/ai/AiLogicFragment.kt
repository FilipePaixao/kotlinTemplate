package com.ifpr.androidapptemplate.ui.ai

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.ifpr.androidapptemplate.R
import com.ifpr.androidapptemplate.baseclasses.Item
import kotlinx.coroutines.launch

class AiLogicFragment : Fragment() {

    private lateinit var promptInput: EditText
    private lateinit var resultText: TextView
    private lateinit var generateButton: Button
    private lateinit var model: GenerativeModel
    private lateinit var productSpinner: Spinner
    private lateinit var selectedProductCard: CardView
    private lateinit var selectedProductName: TextView
    private lateinit var selectedProductDescription: TextView
    private lateinit var selectedProductQuantity: TextView
    private lateinit var selectedProductAddress: TextView
    private lateinit var selectedProductValue: TextView
    
    private var selectedProduct: Item? = null
    private val productsList = mutableListOf<Item>()
    private val productNamesList = mutableListOf<String>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_ai_logic, container, false)

        promptInput = view.findViewById(R.id.prompt_input)
        resultText = view.findViewById(R.id.result_text)
        generateButton = view.findViewById(R.id.btn_generate)
        productSpinner = view.findViewById(R.id.product_spinner)
        selectedProductCard = view.findViewById(R.id.selected_product_card)
        selectedProductName = view.findViewById(R.id.selected_product_name)
        selectedProductDescription = view.findViewById(R.id.selected_product_description)
        selectedProductQuantity = view.findViewById(R.id.selected_product_quantity)
        selectedProductAddress = view.findViewById(R.id.selected_product_address)
        selectedProductValue = view.findViewById(R.id.selected_product_value)

        model = Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel("gemini-2.0-flash")

        loadProducts()
        setupSpinner()

        generateButton.setOnClickListener {
            val prompt = promptInput.text.toString().trim()
            if (prompt.isNotEmpty()) {
                resultText.text = "Aguardando resposta..."
                generateFromPrompt(prompt)
            } else {
                resultText.text = "Digite um prompt para continuar."
            }
        }

        return view
    }

    private fun loadProducts() {
        val databaseRef = FirebaseDatabase.getInstance().getReference("itens")
        
        databaseRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                productsList.clear()
                productNamesList.clear()
                
                // Adicionar item padrão "Nenhum produto selecionado"
                productNamesList.add("Nenhum produto selecionado")
                
                for (userSnapshot in snapshot.children) {
                    for (itemSnapshot in userSnapshot.children) {
                        val item = itemSnapshot.getValue(Item::class.java)
                        if (item != null) {
                            productsList.add(item)
                            val displayName = item.nomeProduto ?: "Produto sem nome"
                            productNamesList.add(displayName)
                        }
                    }
                }
                
                setupSpinnerAdapter()
            }
            
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Erro ao carregar produtos", Toast.LENGTH_SHORT).show()
            }
        })
    }
    
    private fun setupSpinner() {
        productSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == 0) {
                    // "Nenhum produto selecionado"
                    selectedProduct = null
                    selectedProductCard.visibility = View.GONE
                } else {
                    // Produto selecionado (position - 1 porque o primeiro item é "Nenhum produto selecionado")
                    val productIndex = position - 1
                    if (productIndex < productsList.size) {
                        selectedProduct = productsList[productIndex]
                        displaySelectedProduct(selectedProduct!!)
                    }
                }
            }
            
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedProduct = null
                selectedProductCard.visibility = View.GONE
            }
        }
    }
    
    private fun setupSpinnerAdapter() {
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            productNamesList
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        productSpinner.adapter = adapter
    }
    
    private fun displaySelectedProduct(item: Item) {
        selectedProductCard.visibility = View.VISIBLE
        selectedProductName.text = "Produto: ${item.nomeProduto ?: "Não informado"}"
        selectedProductDescription.text = "Descrição: ${item.descricaoProduto ?: "Não informada"}"
        selectedProductQuantity.text = "Quantidade: ${item.quantidadeProduto?.toString() ?: "Não informada"}"
        selectedProductAddress.text = "Endereço: ${item.endereco ?: "Não informado"}"
        selectedProductValue.text = if (item.valorUnitario != null) {
            "Valor Unitário: R$ ${String.format("%.2f", item.valorUnitario)}"
        } else {
            "Valor Unitário: Não informado"
        }
    }
    
    private fun generateFromPrompt(prompt: String) {
        lifecycleScope.launch {
            try {
                val fullPrompt = buildFullPrompt(prompt)
                val response = model.generateContent(fullPrompt)
                resultText.text = response.text ?: "Nenhuma resposta recebida."
            } catch (e: Exception) {
                resultText.text = "Erro ao gerar resposta: ${e.message}"
            }
        }
    }
    
    private fun buildFullPrompt(userPrompt: String): String {
        return if (selectedProduct != null) {
            val product = selectedProduct!!
            val valorUnitarioText = if (product.valorUnitario != null) {
                "R$ ${String.format("%.2f", product.valorUnitario)}"
            } else {
                "Não informado"
            }
            """
            Sobre o produto "${product.nomeProduto ?: "sem nome"}":
            - Descrição: ${product.descricaoProduto ?: "Não informada"}
            - Quantidade: ${product.quantidadeProduto?.toString() ?: "Não informada"}
            - Endereço: ${product.endereco ?: "Não informado"}
            - Valor Unitário: $valorUnitarioText
            
            Pergunta do usuário: $userPrompt
            """.trimIndent()
        } else {
            userPrompt
        }
    }
}