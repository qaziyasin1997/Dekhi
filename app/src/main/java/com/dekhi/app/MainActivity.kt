package com.dekhi.app

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import org.json.JSONArray
import java.net.URL
import kotlin.concurrent.thread

class Movie(val title: String, val cat: String, val year: Int, val premium: Boolean, val url: String)

class MainActivity : Activity() {

    // পরে এখানে movies.json এর raw লিংক বসাবেন। ফাঁকা থাকলে ডেমো মুভি দেখাবে।
    private val moviesUrl = ""

    private val gold = Color.parseColor("#E3A84B")
    private val bg = Color.parseColor("#0F1220")
    private val movies = ArrayList<Movie>()
    private var premium = false
    private lateinit var list: ListView
    private lateinit var status: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)
        root.setPadding(32, 96, 32, 24)

        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        val title = TextView(this)
        title.text = "দেখি"
        title.setTextColor(gold)
        title.textSize = 28f
        title.setTypeface(null, Typeface.BOLD)
        head.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        status = Button(this)
        status.setOnClickListener {
            premium = !premium
            updateStatus()
            refresh()
        }
        head.addView(status)
        root.addView(head)

        list = ListView(this)
        list.divider = null
        list.setOnItemClickListener { _, _, pos, _ ->
            val m = movies[pos]
            if (m.premium && !premium) {
                Toast.makeText(this, "এটি প্রিমিয়াম মুভি। প্রিমিয়াম নিন।", Toast.LENGTH_SHORT).show()
            } else if (m.url.isBlank()) {
                Toast.makeText(this, "এই মুভির ভিডিও লিংক নেই।", Toast.LENGTH_SHORT).show()
            } else {
                play(m)
            }
        }
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        updateStatus()
        movies.add(Movie("পদ্মার মাঝি", "নাটক", 1985, false, ""))
        movies.add(Movie("সোনার কেল্লা", "অ্যাডভেঞ্চার", 1974, true, ""))
        movies.add(Movie("মেঘ ও রোদ", "রোমান্স", 2016, false, ""))
        refresh()
        if (moviesUrl.isNotBlank()) loadMovies()
    }

    private fun updateStatus() {
        status.text = if (premium) "প্রিমিয়াম" else "ফ্রি"
    }

    private fun refresh() {
        val labels = movies.map {
            (if (it.premium && !premium) "🔒 " else "") + it.title + "\n" + it.cat + " • " + it.year
        }
        list.adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(Color.parseColor("#F3ECDD"))
                v.setPadding(24, 28, 24, 28)
                return v
            }
        }
    }

    private fun loadMovies() {
        thread {
            try {
                val arr = JSONArray(URL(moviesUrl).readText())
                val items = ArrayList<Movie>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    items.add(Movie(o.optString("t"), o.optString("c"), o.optInt("y"), o.optInt("p") == 1, o.optString("u")))
                }
                runOnUiThread {
                    if (items.isNotEmpty()) {
                        movies.clear()
                        movies.addAll(items)
                        refresh()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "মুভির তালিকা আনা যায়নি।", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun play(m: Movie) {
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        var player: ExoPlayer? = null

        if (m.url.startsWith("ia:")) {
            val web = WebView(this)
            web.settings.javaScriptEnabled = true
            web.loadUrl("https://archive.org/embed/" + m.url.removePrefix("ia:"))
            dialog.setContentView(web)
        } else {
            val view = PlayerView(this)
            val p = ExoPlayer.Builder(this).build()
            view.player = p
            p.setMediaItem(MediaItem.fromUri(m.url))
            p.prepare()
            p.playWhenReady = true
            player = p
            dialog.setContentView(view)
        }
        dialog.setOnDismissListener { player?.release() }
        dialog.show()
    }
}
