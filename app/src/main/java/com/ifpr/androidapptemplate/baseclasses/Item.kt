package com.ifpr.androidapptemplate.baseclasses

data class Item(
    var endereco: String? = null,
    val base64Image: String? = null,
    val imageUrl: String? = null,
    var descricaoProduto: String? = null,
    var nomeProduto: String? = null,
    var quantidadeProduto: Int? = null,
    var valorUnitario: Double? = null
)
