package com.freshidentity.browser

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.*
import org.mozilla.geckoview.*
import java.net.URLEncoder

class MainActivity : Activity() {
    private lateinit var runtime: GeckoRuntime
    private lateinit var browser: GeckoView
    private lateinit var address: EditText
    private lateinit var profileButton: Button
    private lateinit var tabsButton: Button
    private lateinit var privateButton: Button
    private data class Tab(val session: GeckoSession, val profileId: String, val privateMode: Boolean)
    private val tabs = mutableListOf<Tab>()
    private var active = 0
    private var profileName = "Default"
    private var profileId = "default"
    private var privateMode = false
    private val prefs by lazy { getSharedPreferences("profiles", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(13, 17, 27)
        window.navigationBarColor = Color.rgb(13, 17, 27)
        runtime = GeckoRuntime.create(this)
        buildUi()
        newTab("https://search.brave.com")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = 1; setBackgroundColor(Color.rgb(13,17,27)) }
        val row1 = LinearLayout(this).apply { orientation = 0; gravity = Gravity.CENTER_VERTICAL; setPadding(7,8,7,5) }
        profileButton = button("Default").also { it.setOnClickListener { showProfiles() } }
        address = EditText(this).apply {
            hint = "Search or enter address"; setSingleLine(true); textSize = 14f
            setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(35,43,58)); setPadding(12,0,12,0)
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, action, _ -> if (action == EditorInfo.IME_ACTION_GO) { navigate(); true } else false }
        }
        row1.addView(profileButton, LinearLayout.LayoutParams(90,44))
        row1.addView(address, LinearLayout.LayoutParams(0,44,1f).apply { setMargins(6,0,6,0) })
        row1.addView(button("GO").also { it.setOnClickListener { navigate() } }, LinearLayout.LayoutParams(50,44))
        root.addView(row1)
        val row2 = LinearLayout(this).apply { orientation = 0; gravity = Gravity.CENTER; setPadding(6,0,6,5) }
        val controls = listOf(
            button("‹").also { it.setOnClickListener { current()?.goBack() } },
            button("›").also { it.setOnClickListener { current()?.goForward() } },
            button("↻").also { it.setOnClickListener { current()?.reload() } },
            button("Tabs 1").also { tabsButton = it; it.setOnClickListener { showTabs() } },
            button("+").also { it.setOnClickListener { newTab("about:blank") } },
            button("Private").also { privateButton = it; it.setOnClickListener { togglePrivate() } }
        )
        controls.forEach { row2.addView(it, LinearLayout.LayoutParams(0,42,1f).apply { setMargins(2,0,2,0) }) }
        root.addView(row2)
        browser = GeckoView(this)
        root.addView(browser, LinearLayout.LayoutParams(-1,0,1f))
        root.addView(TextView(this).apply {
            text = "FRESH IDENTITY  •  TRACKING PROTECTION ON"; textSize = 10f
            gravity = Gravity.CENTER; setTextColor(Color.rgb(130,148,174)); setPadding(4,8,4,8)
        })
        setContentView(root)
    }

    private fun button(label: String) = Button(this).apply {
        text = label; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
        backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(43,55,75))
        minWidth = 0; minimumWidth = 0; setPadding(2,0,2,0)
    }

    private fun newTab(uri: String) {
        val settings = GeckoSessionSettings.Builder()
            .contextId(if (privateMode) null else profileId)
            .usePrivateMode(privateMode)
            .useTrackingProtection(true)
            .build()
        val session = GeckoSession(settings)
        session.open(runtime)
        tabs.add(Tab(session, profileId, privateMode))
        active = tabs.lastIndex
        browser.setSession(session)
        address.setText(if (uri == "about:blank") "" else uri)
        if (uri != "about:blank") session.loadUri(uri)
        refresh()
    }

    private fun current() = tabs.getOrNull(active)?.session

    private fun navigate() {
        var value = address.text.toString().trim()
        if (value.isBlank()) return
        if (!value.contains("://") && !value.startsWith("about:")) {
            value = if (value.contains(".") && !value.contains(" "))
                "https://$value" else "https://search.brave.com/search?q=" + URLEncoder.encode(value, "UTF-8")
        }
        current()?.loadUri(value)
        address.setText(value)
    }

    private fun togglePrivate() {
        privateMode = !privateMode
        newTab("about:blank")
        Toast.makeText(this, if (privateMode) "Private session started" else "Normal session started", Toast.LENGTH_SHORT).show()
    }

    private fun showProfiles() {
        val names = (prefs.getString("names", "Default") ?: "Default").split("|").filter { it.isNotBlank() }.distinct().toMutableList()
        val options = (names + "＋ Create profile").toTypedArray()
        AlertDialog.Builder(this).setTitle("Browser profiles").setItems(options) { _, index ->
            if (index == options.lastIndex) {
                val input = EditText(this).apply { hint = "Profile name" }
                AlertDialog.Builder(this).setTitle("New profile").setView(input)
                    .setPositiveButton("Create") { _, _ ->
                        val name = input.text.toString().trim().ifBlank { "Profile ${names.size + 1}" }
                        if (name !in names) names.add(name)
                        prefs.edit().putString("names", names.joinToString("|")).apply()
                        selectProfile(name)
                    }.setNegativeButton("Cancel", null).show()
            } else selectProfile(names[index])
        }.show()
    }

    private fun selectProfile(name: String) {
        profileName = name
        profileId = if (name == "Default") "default" else "profile-" + name.lowercase().replace(Regex("[^a-z0-9]+"), "-")
        privateMode = false
        newTab("about:blank")
    }

    private fun showTabs() {
        val labels = tabs.mapIndexed { i, tab -> "Tab ${i+1} • ${if (tab.privateMode) "Private" else tab.profileId}" }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Open tabs").setItems(labels) { _, index ->
            active = index; browser.setSession(tabs[index].session); refresh()
        }.setNegativeButton("Close current") { _, _ -> closeTab() }
            .setPositiveButton("Done", null).show()
    }

    private fun closeTab() {
        if (tabs.size <= 1) { current()?.loadUri("about:blank"); return }
        tabs.removeAt(active).session.close()
        active = (active - 1).coerceAtLeast(0)
        browser.setSession(tabs[active].session)
        refresh()
    }

    private fun refresh() {
        tabsButton.text = "Tabs ${tabs.size}"
        profileButton.text = profileName.take(10)
        privateButton.text = if (privateMode) "Private ON" else "Private"
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        val session = current()
        if (session != null) session.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        tabs.forEach { if (it.session.isOpen) it.session.close() }
        tabs.clear()
        super.onDestroy()
    }
}
