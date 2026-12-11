package com.vibe.soundmeter

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.vibe.soundmeter.data.SessionCsv
import com.vibe.soundmeter.data.SessionEntity
import com.vibe.soundmeter.data.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    private val repo by lazy { SessionRepository(this) }
    private val adapter = SessionAdapter()
    private var sessions: List<SessionEntity> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        val recycler = findViewById<RecyclerView>(R.id.session_list)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter
        findViewById<Button>(R.id.export_button).setOnClickListener { exportCsv() }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            sessions = withContext(Dispatchers.IO) { repo.all() }
            adapter.submit(sessions)
            findViewById<View>(R.id.empty_view).visibility =
                if (sessions.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun exportCsv() {
        if (sessions.isEmpty()) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.export_subject))
            putExtra(Intent.EXTRA_TEXT, SessionCsv.build(sessions))
        }
        startActivity(Intent.createChooser(intent, getString(R.string.export_csv)))
    }

    private class SessionAdapter : RecyclerView.Adapter<SessionViewHolder>() {

        private var items: List<SessionEntity> = emptyList()
        private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

        fun submit(items: List<SessionEntity>) {
            this.items = items
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_session, parent, false)
            return SessionViewHolder(view)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
            holder.bind(items[position], dateFormat)
        }
    }

    private class SessionViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        private val title: TextView = view.findViewById(R.id.session_title)
        private val values: TextView = view.findViewById(R.id.session_values)

        fun bind(session: SessionEntity, dateFormat: SimpleDateFormat) {
            title.text = itemView.context.getString(
                R.string.session_title,
                dateFormat.format(Date(session.startedAt)),
                session.durationMs / 1000
            )
            values.text = itemView.context.getString(
                R.string.session_values,
                session.minDb.toInt(), session.leqDb.toInt(), session.maxDb.toInt()
            )
        }
    }
}
