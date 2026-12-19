package top.niunaijun.blackboxa.spaces

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class AppPickerActivity : Activity() {
    private class Item(val pkg: String, val label: String, val icon: Drawable)

    private var items: List<Item> = emptyList()
    private val selected = linkedSetOf<String>()
    private lateinit var adapter: BaseAdapter
    private lateinit var addBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val exclude = (intent.getStringArrayExtra("exclude") ?: emptyArray()).toSet()

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.fitsSystemWindows = true
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.setBackgroundColor(Color.WHITE)
        root.setPadding(dp(16), dp(8), dp(16), dp(8))

        val title = TextView(this)
        title.text = "انتخاب برنامه‌ها"
        title.textSize = 20f
        title.setTextColor(Color.BLACK)
        root.addView(title, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val grid = GridView(this)
        grid.numColumns = 4
        grid.verticalSpacing = dp(8)
        grid.horizontalSpacing = dp(8)
        grid.setPadding(0, dp(12), 0, 0)
        adapter = object : BaseAdapter() {
            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val item = items[position]
                val cell = LinearLayout(this@AppPickerActivity)
                cell.orientation = LinearLayout.VERTICAL
                cell.gravity = Gravity.CENTER_HORIZONTAL
                cell.setPadding(dp(4), dp(8), dp(4), dp(8))
                cell.background = if (selected.contains(item.pkg))
                    roundBg(this@AppPickerActivity, 0x221A73E8, 0xFF1A73E8.toInt(), 3, 12)
                else
                    roundBg(this@AppPickerActivity, Color.TRANSPARENT, Color.TRANSPARENT, 3, 12)
                val icon = ImageView(this@AppPickerActivity)
                icon.setImageDrawable(item.icon)
                cell.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
                val label = TextView(this@AppPickerActivity)
                label.text = item.label
                label.maxLines = 1
                label.ellipsize = android.text.TextUtils.TruncateAt.END
                label.gravity = Gravity.CENTER
                label.textSize = 12f
                label.setTextColor(Color.BLACK)
                cell.addView(label, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                return cell
            }
        }
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, position, _ ->
            val pkg = items[position].pkg
            if (!selected.remove(pkg)) selected.add(pkg)
            addBtn.text = "افزودن (${selected.size})"
            adapter.notifyDataSetChanged()
        }
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        addBtn = Button(this)
        addBtn.text = "افزودن (0)"
        addBtn.setOnClickListener {
            val r = Intent()
            r.putExtra("selected", selected.toTypedArray())
            setResult(RESULT_OK, r)
            finish()
        }
        root.addView(addBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
        setContentView(root)

        Thread {
            val pm = packageManager
            val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(launch, 0)
                .map { it.activityInfo.packageName }
                .distinct()
                .filter { it != packageName && !exclude.contains(it) }
                .mapNotNull { p ->
                    try {
                        val ai = pm.getApplicationInfo(p, 0)
                        Item(p, pm.getApplicationLabel(ai).toString(), pm.getApplicationIcon(ai))
                    } catch (e: Exception) {
                        null
                    }
                }
                .sortedBy { it.label.lowercase() }
            runOnUiThread {
                items = list
                adapter.notifyDataSetChanged()
            }
        }.start()
    }
}
