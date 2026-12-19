package top.niunaijun.blackboxa.spaces

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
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
import android.widget.Toast
import top.niunaijun.blackbox.BlackBoxCore
import java.io.File

class SpaceActivity : Activity() {
    private val reqPick = 1
    private var spaceId = -1
    private lateinit var space: Space
    private lateinit var adapter: BaseAdapter
    private lateinit var empty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        spaceId = intent.getIntExtra("id", -1)
        val found = SpacesStore.load(this).firstOrNull { it.id == spaceId }
        if (found == null) {
            finish()
            return
        }
        space = found

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.fitsSystemWindows = true
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.setBackgroundColor(Color.WHITE)
        root.setPadding(dp(16), dp(8), dp(16), dp(8))

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        val title = TextView(this)
        title.text = space.name
        title.textSize = 20f
        title.setTextColor(Color.BLACK)
        val plus = Button(this)
        plus.text = "+"
        plus.textSize = 22f
        plus.setOnClickListener {
            val i = Intent(this, AppPickerActivity::class.java)
            i.putExtra("exclude", space.apps.toTypedArray())
            startActivityForResult(i, reqPick)
        }
        bar.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(plus, LinearLayout.LayoutParams(dp(56), dp(48)))
        root.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        empty = TextView(this)
        empty.text = "هنوز برنامه‌ای اضافه نشده. با دکمه‌ی + برنامه اضافه کن."
        empty.gravity = Gravity.CENTER
        empty.setPadding(0, dp(48), 0, 0)
        root.addView(empty, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val grid = GridView(this)
        grid.numColumns = 4
        grid.verticalSpacing = dp(16)
        grid.setPadding(0, dp(16), 0, 0)
        adapter = object : BaseAdapter() {
            override fun getCount() = space.apps.size
            override fun getItem(position: Int) = space.apps[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val pkg = space.apps[position]
                val cell = LinearLayout(this@SpaceActivity)
                cell.orientation = LinearLayout.VERTICAL
                cell.gravity = Gravity.CENTER_HORIZONTAL
                val icon = ImageView(this@SpaceActivity)
                val label = TextView(this@SpaceActivity)
                label.maxLines = 1
                label.ellipsize = android.text.TextUtils.TruncateAt.END
                label.gravity = Gravity.CENTER
                label.textSize = 12f
                label.setTextColor(Color.BLACK)
                try {
                    val ai = packageManager.getApplicationInfo(pkg, 0)
                    icon.setImageDrawable(packageManager.getApplicationIcon(ai))
                    label.text = packageManager.getApplicationLabel(ai)
                } catch (e: Exception) {
                    label.text = pkg
                }
                cell.addView(icon, LinearLayout.LayoutParams(dp(52), dp(52)))
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.topMargin = dp(4)
                cell.addView(label, lp)
                return cell
            }
        }
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, position, _ ->
            try {
                BlackBoxCore.get().launchApk(space.apps[position], spaceId)
            } catch (e: Throwable) {
                Toast.makeText(this, "اجرا ناموفق: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
        grid.setOnItemLongClickListener { _, _, position, _ ->
            val pkg = space.apps[position]
            AlertDialog.Builder(this)
                .setTitle("حذف از این فضا؟")
                .setPositiveButton("حذف") { _, _ ->
                    space.apps.remove(pkg)
                    SpacesStore.update(this, space)
                    updateUi()
                }
                .setNegativeButton("لغو", null)
                .show()
            true
        }
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        updateUi()
    }

    private fun ensureUser() {
        try {
            val core = BlackBoxCore.get()
            core.javaClass.getMethod("createUser", Int::class.javaPrimitiveType).invoke(core, spaceId)
        } catch (e: Throwable) {
            // user may already exist or method may not exist; ignore
        }
    }

    private fun updateUi() {
        empty.visibility = if (space.apps.isEmpty()) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != reqPick || resultCode != RESULT_OK || data == null) return
        val selected = data.getStringArrayExtra("selected") ?: return
        if (selected.isEmpty()) return
        Toast.makeText(this, "در حال افزودن برنامه‌ها...", Toast.LENGTH_SHORT).show()
        Thread {
            for (pkg in selected) {
                try {
                    val ai = packageManager.getApplicationInfo(pkg, 0)
                    ensureUser()
                    BlackBoxCore.get().installPackageAsUser(File(ai.sourceDir), spaceId)
                    runOnUiThread {
                        if (!space.apps.contains(pkg)) space.apps.add(pkg)
                        SpacesStore.update(this, space)
                        updateUi()
                    }
                } catch (e: Throwable) {
                    runOnUiThread {
                        Toast.makeText(this, "افزودن $pkg ناموفق: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }.start()
    }
}
