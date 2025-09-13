package br.edu.utfpr.cataractdetect

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class HistoricoActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        val historyListView = findViewById<ListView>(R.id.historyListView)
        val historyList = intent.getStringArrayListExtra("historyList") ?: arrayListOf()

        val adapter = object : ArrayAdapter<String>(this, R.layout.item_history, historyList) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: layoutInflater.inflate(R.layout.item_history, parent, false)

                val textDate = view.findViewById<TextView>(R.id.textDate)
                val textResult = view.findViewById<TextView>(R.id.textResult)
                val textConfidence = view.findViewById<TextView>(R.id.textConfidence)

                val item = getItem(position)

                val regex = Regex("""date=(.*?), result=(.*?), confidence=(.*?)\)""")
                val match = regex.find(item!!)

                if (match != null) {
                    val date = match.groupValues[1]
                    val result = match.groupValues[2]
                    val confidence = match.groupValues[3].toFloat()

                    textDate.text = "Data: $date"
                    textResult.text = "Resultado: $result"
                    textConfidence.text = "Porcentagem: ${"%.2f".format(confidence)}%"
                } else {
                    textDate.text = item
                    textResult.text = ""
                    textConfidence.text = ""
                }

                return view
            }
        }

        historyListView.adapter = adapter
    }
}
