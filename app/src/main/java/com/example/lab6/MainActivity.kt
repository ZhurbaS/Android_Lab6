package com.example.lab6

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class CurrencyRate(
    val txt: String,
    val rate: Double,
    val cc: String
) {
    override fun toString(): String {
        return "$txt ($cc)"
    }
}

interface NbuApi {
    @GET("NBUStatService/v1/statdirectory/exchange?json")
    fun getRates(): Call<List<CurrencyRate>>
}

class MainActivity : AppCompatActivity() {

    private lateinit var spinner: Spinner
    private lateinit var etAmount: EditText
    private lateinit var tvResult: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnConvert: Button

    private var ratesList: List<CurrencyRate> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spinner = findViewById(R.id.spinnerCurrency)
        etAmount = findViewById(R.id.etAmount)
        tvResult = findViewById(R.id.tvResult)
        progressBar = findViewById(R.id.progressBar)
        btnConvert = findViewById(R.id.btnConvert)

        loadCurrencyRates()

        btnConvert.setOnClickListener {
            calculateExchange()
        }
    }

    private fun loadCurrencyRates() {
        progressBar.visibility = View.VISIBLE
        tvResult.text = "Завантаження курсів..."

        val retrofit = Retrofit.Builder()
            .baseUrl("https://bank.gov.ua/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(NbuApi::class.java)

        api.getRates().enqueue(object : Callback<List<CurrencyRate>> {
            override fun onResponse(call: Call<List<CurrencyRate>>, response: Response<List<CurrencyRate>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body() != null) {
                    ratesList = response.body()!!
                    setupSpinner()
                    tvResult.text = "Курси успішно оновлено!"
                } else {
                    tvResult.text = "Помилка сервера НБУ"
                }
            }

            @SuppressLint("SetTextI18n")
            override fun onFailure(call: Call<List<CurrencyRate>>, t: Throwable) {
                progressBar.visibility = View.GONE
                tvResult.text = "Помилка мережі: ${t.message}"
            }
        })
    }

    private fun setupSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, ratesList)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
    }

    @SuppressLint("DefaultLocale")
    private fun calculateExchange() {
        val amountStr = etAmount.text.toString()
        if (amountStr.isEmpty()) {
            etAmount.error = "Введіть суму"
            return
        }

        if (ratesList.isEmpty()) {
            Toast.makeText(this, "Курси ще не завантажено", Toast.LENGTH_SHORT).show()
            return
        }

        val amountUah = amountStr.toDouble()
        val selectedCurrency = spinner.selectedItem as CurrencyRate

        val result = amountUah / selectedCurrency.rate

        tvResult.text = String.format("%.2f UAH = %.2f %s", amountUah, result, selectedCurrency.cc)
    }
}