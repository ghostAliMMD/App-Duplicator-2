package top.niunaijun.blackboxa.spaces

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.TextView

class SpacesActivity : Activity() {
    private var shown: List<Space> = emptyList()
    private var query = ""
    private lateinit var grid: GridView
    private lateinit var adapter: BaseAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.fitsSystemWindows = true
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.setBackgroundColor(Color.WHITE)
        root.setPadding(dp(16), dp(8), dp(16), dp(8))

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL

        val search = EditText(this)
        search.hint = "جستجو در فضاها..."
        search.setSingleLine()
        search.background = roundBg(this, 0xFFF1F1F1.toInt(), 0, 0, 24)
        search.setPadding(dp(16), dp(10), dp(16), dp(10))
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString() ?: ""
                refresh()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        val plus = Button(this)
        plus.text = "+"
        plus.textSize = 22f
        plus.setOnClickListener { askName() }

        bar.addView(search, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val plusLp = LinearLayout.LayoutParams(dp(56), dp(48))
        plusLp.marginStart = dp(8)
        bar.addView(plus, plusLp)
        root.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val colW = (resources.displayMetrics.widthPixels - dp(32) - 2 * dp(12)) / 3

        grid = GridView(this)
        grid.numColumns = 3
        grid.horizontalSpacing = dp(12)
        grid.verticalSpacing = dp(16)
        grid.setPadding(0, dp(16), 0, 0)
        adapter = object : BaseAdapter() {
            override fun getCount() = shown.size
            override fun getItem(position: Int) = shown[position]
            override fun getItemId(position: Int) = shown[position].id.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val s = shown[position]
                val tile = LinearLayout(this@SpacesActivity)
                tile.orientation = LinearLayout.VERTICAL
                tile.gravity = Gravity.CENTER_HORIZONTAL

                val box = TextView(this@SpacesActivity)
                box.gravity = Gravity.CENTER
                box.textSize = 34f
                box.setTextColor(Color.WHITE)
                box.text = s.name.trim().take(1).uppercase()
                val color = Color.HSVToColor(floatArrayOf(((s.id * 47) % 360).toFloat(), 0.5f, 0.8f))
                box.background = roundBg(this@SpacesActivity, color, 0, 0, 18)
                tile.addView(box, LinearLayout.LayoutParams(colW, colW))

                val label = TextView(this@SpacesActivity)
                label.text = s.name
                label.maxLines = 1
                label.ellipsize = android.text.TextUtils.TruncateAt.END
                label.gravity = Gravity.CENTER
                label.setTextColor(Color.BLACK)
                label.textSize = 14f
                val lp = LinearLayout.LayoutParams(colW, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.topMargin = dp(6)
                tile.addView(label, lp)
                return tile
            }
        }
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, position, _ ->
            val i = Intent(this, SpaceActivity::class.java)
            i.putExtra("id", shown[position].id)
            startActivity(i)
        }
        grid.setOnItemLongClickListener { _, _, position, _ ->
            val s = shown[position]
            AlertDialog.Builder(this)
                .setTitle(s.name)
                .setItems(arrayOf("تغییر نام", "حذف فضا")) { _, which ->
                    if (which == 0) rename(s) else confirmDelete(s)
                }.show()
            true
        }
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val all = SpacesStore.load(this)
        shown = if (query.isBlank()) all else all.filter { it.name.contains(query, ignoreCase = true) }
        adapter.notifyDataSetChanged()
    }

    private fun askName() {
        val input = EditText(this)
        input.hint = "اسم فضا"
        input.setSingleLine()
        AlertDialog.Builder(this)
            .setTitle("فضای جدید")
            .setView(input)
            .setPositiveButton("ساخت") { _, _ ->
                val n = input.text.toString().trim()
                if (n.isNotEmpty()) {
                    SpacesStore.create(this, n)
                    refresh()
                }
            }
            .setNegativeButton("لغو", null)
            .show()
    }

    private fun rename(s: Space) {
        val input = EditText(this)
        input.setText(s.name)
        input.setSingleLine()
        AlertDialog.Builder(this)
            .setTitle("تغییر نام")
            .setView(input)
            .setPositiveButton("ذخیره") { _, _ ->
                val n = input.text.toString().trim()
                if (n.isNotEmpty()) {
                    s.name = n
                    SpacesStore.update(this, s)
                    refresh()
                }
            }
            .setNegativeButton("لغو", null)
            .show()
    }

    private fun confirmDelete(s: Space) {
        AlertDialog.Builder(this)
            .setTitle("حذف «${s.name}»؟")
            .setMessage("فضا از لیست حذف می‌شه.")
            .setPositiveButton("حذف") { _, _ ->
                SpacesStore.delete(this, s.id)
                refresh()
            }
            .setNegativeButton("لغو", null)
            .show()
    }
}
