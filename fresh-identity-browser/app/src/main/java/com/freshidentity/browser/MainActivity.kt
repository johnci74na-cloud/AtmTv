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
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var runtime: GeckoRuntime
    private lateinit var browser: GeckoView
    private lateinit var address: EditText
    private lateinit var progress: ProgressBar
    private lateinit var profileButton: Button
    private lateinit var tabsButton: Button
    private lateinit var privateButton: Button
    private val tabs = mutableListOf<Tab>()
    private var active = 0
    private var profileName = "Default"
    private var profileId = "default"
    private var privateMode = false
    private var searchEngine = "Brave"
    private val prefs by lazy { getSharedPreferences("fresh_identity", MODE_PRIVATE) }
    private val history = mutableListOf<String>()
    private val bookmarks = mutableListOf<String>()

    private data class Tab(
        val session: GeckoSession,
        val profileId: String,
        val profileName: String,
        val privateMode: Boolean,
        var url: String = "about:blank",
        var title: String = "New tab"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 17, 29)
        window.navigationBarColor = Color.rgb(12, 17, 29)
        history.addAll(prefs.getString("history", "").orEmpty().split("\n").filter { it.startsWith("http") }.take(100))
        bookmarks.addAll(prefs.getString("bookmarks", "").orEmpty().split("\n").filter { it.startsWith("http") })
        searchEngine = prefs.getString("search_engine", "Brave") ?: "Brave"
        runtime = GeckoRuntime.create(this)
        buildUi()
        newTab("https://search.brave.com")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = 1; setBackgroundColor(Color.rgb(12, 17, 29)) }
        val top = LinearLayout(this).apply { orientation = 0; gravity = Gravity.CENTER_VERTICAL; setPadding(8, 8, 8, 5) }
        profileButton = button("Default").also { it.setOnClickListener { showProfiles() } }
        address = EditText(this).apply {
            hint = "Search or enter address"; setSingleLine(true); textSize = 14f
            setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(34, 43, 59)); setPadding(12, 0, 12, 0)
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, action, _ -> if (action == EditorInfo.IME_ACTION_GO) { navigate(); true } else false }
        }
        top.addView(profileButton, LinearLayout.LayoutParams(88, 44))
        top.addView(address, LinearLayout.LayoutParams(0, 44, 1f).apply { setMargins(6, 0, 6, 0) })
        top.addView(button("GO").also { it.setOnClickListener { navigate() } }, LinearLayout.LayoutParams(48, 44))
        root.addView(top)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; visibility = ProgressBar.GONE
        }
        root.addView(progress, LinearLayout.LayoutParams(-1, 3))
        val controls = LinearLayout(this).apply { orientation = 0; gravity = Gravity.CENTER; setPadding(6, 2, 6, 6) }
        val buttons = listOf(
            button("‹").also { it.setOnClickListener { current()?.goBack() } },
            button("›").also { it.setOnClickListener { current()?.goForward() } },
            button("↻").also { it.setOnClickListener { current()?.reload() } },
            button("Tabs 1").also { tabsButton = it; it.setOnClickListener { showTabs() } },
            button("+").also { it.setOnClickListener { newTab("about:blank") } },
            button("Private").also { privateButton = it; it.setOnClickListener { togglePrivate() } },
            button("⋮").also { it.setOnClickListener { showMenu() } }
        )
        buttons.forEach { controls.addView(it, LinearLayout.LayoutParams(0, 42, 1f).apply { setMargins(2, 0, 2, 0) }) }
        root.addView(controls)
        browser = GeckoView(this)
        root.addView(browser, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "FRESH IDENTITY  •  TRACKING PROTECTION ENABLED"
            textSize = 10f; gravity = Gravity.CENTER
            setTextColor(Color.rgb(132, 150, 177)); setPadding(4, 8, 4, 8)
        })
        setContentView(root)
    }

    private fun button(label: String) = Button(this).apply {
        text = label; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
        backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(43, 55, 75))
        minWidth = 0; minimumWidth = 0; setPadding(2, 0, 2, 0)
    }

    private fun newTab(uri: String) {
        val settings = GeckoSessionSettings.Builder()
            .contextId(if (privateMode) null else profileId)
            .usePrivateMode(privateMode)
            .useTrackingProtection(true)
            .build()
        val session = GeckoSession(settings)
        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                runOnUiThread {
                    val tab = tabs.find { it.session === session }
                    if (tab != null) {
                        recordVerificationSignal(url)
                        tab.url = url
                        if (tabs.indexOf(tab) == active) address.setText(url)
                    }
                    progress.progress = 5
                    progress.visibility = ProgressBar.VISIBLE
                }
            }
            override fun onProgressChange(session: GeckoSession, value: Int) {
                runOnUiThread {
                    if (tabs.getOrNull(active)?.session === session) {
                        progress.progress = value
                        if (value >= 100) progress.visibility = ProgressBar.GONE
                    }
                }
            }
            override fun onPageStop(session: GeckoSession, success: Boolean) {
                runOnUiThread {
                    val tab = tabs.find { it.session === session } ?: return@runOnUiThread
                    if (tab.url.startsWith("http")) {
                        history.remove(tab.url); history.add(0, tab.url)
                        while (history.size > 100) history.removeAt(history.lastIndex)
                        persistLists()
                    }
                    if (tabs.getOrNull(active)?.session === session) progress.visibility = ProgressBar.GONE
                }
            }
        }
        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String) {
                runOnUiThread { tabs.find { it.session === session }?.title = title }
            }
        }
        session.open(runtime)
        tabs.add(Tab(session, profileId, profileName, privateMode, uri))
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
            value = if (value.contains(".") && !value.contains(" ")) "https://" + value else {
                val base = if (searchEngine == "DuckDuckGo") "https://duckduckgo.com/?q=" else "https://search.brave.com/search?q="
                base + URLEncoder.encode(value, "UTF-8")
            }
        }
        tabs.getOrNull(active)?.url = value
        current()?.loadUri(value)
        address.setText(value)
    }

    private fun togglePrivate() {
        privateMode = !privateMode
        newTab("about:blank")
        Toast.makeText(this, if (privateMode) "Private tab opened" else "Normal tab opened", Toast.LENGTH_SHORT).show()
    }

    private fun profileNames(): MutableList<String> =
        (prefs.getString("profile_names", "Default") ?: "Default").split("\n").filter { it.isNotBlank() }.distinct().toMutableList()

    private fun profileKey(name: String) = "profile_id_" + name

    private fun idForProfile(name: String): String {
        if (name == "Default") return "default"
        val old = prefs.getString(profileKey(name), null)
        if (old != null) return old
        val id = "p-" + UUID.randomUUID().toString()
        prefs.edit().putString(profileKey(name), id).apply()
        return id
    }

    private fun showProfiles() {
        val names = profileNames()
        val choices = names + "＋ Create profile"
        AlertDialog.Builder(this).setTitle("Choose browser profile")
            .setItems(choices.toTypedArray()) { _, index ->
                if (index == names.size) createProfile(names) else selectProfile(names[index])
            }
            .setNeutralButton("Manage") { _, _ -> manageProfiles() }.show()
    }

    private fun createProfile(names: MutableList<String>) {
        val input = EditText(this).apply { hint = "Profile name" }
        AlertDialog.Builder(this).setTitle("Create isolated profile").setView(input)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isBlank() || name == "Default" || name in names) {
                    Toast.makeText(this, "Choose a unique profile name", Toast.LENGTH_SHORT).show()
                } else {
                    names.add(name)
                    prefs.edit().putString("profile_names", names.joinToString("\n")).apply()
                    idForProfile(name)
                    selectProfile(name)
                }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun manageProfiles() {
        val names = profileNames().filter { it != "Default" }
        if (names.isEmpty()) {
            AlertDialog.Builder(this).setMessage("No extra profiles yet.").setPositiveButton("OK", null).show()
            return
        }
        AlertDialog.Builder(this).setTitle("Select profile to remove").setItems(names.toTypedArray()) { _, index ->
            val name = names[index]
            AlertDialog.Builder(this).setMessage("Remove '" + name + "' from the profile list? Local browser data may remain until app data is cleared.")
                .setPositiveButton("Remove") { _, _ ->
                    val remaining = profileNames().filter { it != name }
                    prefs.edit().putString("profile_names", remaining.joinToString("\n")).remove(profileKey(name)).apply()
                    if (profileName == name) selectProfile("Default")
                    else Toast.makeText(this, "Profile removed from list", Toast.LENGTH_SHORT).show()
                }.setNegativeButton("Cancel", null).show()
        }.show()
    }

    private fun selectProfile(name: String) {
        profileName = name; profileId = idForProfile(name); privateMode = false
        newTab("about:blank")
    }

    private fun showTabs() {
        val labels = tabs.mapIndexed { i, tab ->
            (if (i == active) "● " else "") + (i + 1).toString() + ". " + tab.title.take(24) +
                " • " + if (tab.privateMode) "Private" else tab.profileName
        }
        AlertDialog.Builder(this).setTitle("Open tabs (" + tabs.size + ")")
            .setItems(labels.toTypedArray()) { _, index ->
                active = index; browser.setSession(tabs[index].session)
                address.setText(if (tabs[index].url == "about:blank") "" else tabs[index].url)
                privateMode = tabs[index].privateMode
                profileName = tabs[index].profileName; profileId = tabs[index].profileId
                refresh()
            }
            .setNeutralButton("Close current") { _, _ -> closeTab() }
            .setPositiveButton("New tab") { _, _ -> newTab("about:blank") }.show()
    }

    private fun closeTab() {
        if (tabs.size <= 1) {
            current()?.loadUri("about:blank"); tabs.getOrNull(active)?.url = "about:blank"; address.setText("")
            return
        }
        tabs.removeAt(active).session.close()
        active = (active - 1).coerceAtLeast(0)
        browser.setSession(tabs[active].session)
        privateMode = tabs[active].privateMode
        profileName = tabs[active].profileName; profileId = tabs[active].profileId
        address.setText(if (tabs[active].url == "about:blank") "" else tabs[active].url)
        refresh()
    }

    private fun showMenu() {
        val items = arrayOf("Add bookmark", "Bookmarks", "Recent history", "Account manager", "Privacy diagnostics", "Verification event log", "Privacy & settings", "Clear local history")
        AlertDialog.Builder(this).setTitle("Browser menu").setItems(items) { _, which ->
            when (which) {
                0 -> addBookmark()
                1 -> showSavedList(bookmarks, "Bookmarks")
                2 -> showSavedList(history, "Recent history")
                3 -> showAccountManager()
                4 -> showPrivacyDiagnostics()
                5 -> showVerificationLog()
                6 -> showSettings()
                7 -> AlertDialog.Builder(this).setMessage("Clear the locally saved history list? This does not clear website cookies or GeckoView cache.")
                    .setPositiveButton("Clear") { _, _ -> history.clear(); persistLists(); Toast.makeText(this, "Local history cleared", Toast.LENGTH_SHORT).show() }
                    .setNegativeButton("Cancel", null).show()
            }
        }.show()
    }

    private fun addBookmark() {
        val url = tabs.getOrNull(active)?.url ?: return
        if (!url.startsWith("http")) {
            Toast.makeText(this, "Open a website first", Toast.LENGTH_SHORT).show(); return
        }
        if (url !in bookmarks) bookmarks.add(0, url)
        persistLists(); Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show()
    }

    private fun showSavedList(items: List<String>, title: String) {
        if (items.isEmpty()) {
            AlertDialog.Builder(this).setTitle(title).setMessage("Nothing saved yet.").setPositiveButton("OK", null).show(); return
        }
        AlertDialog.Builder(this).setTitle(title).setItems(items.toTypedArray()) { _, index ->
            address.setText(items[index]); navigate()
        }.setNegativeButton("Close", null).show()
    }

    // Stores account labels only; never collect passwords or verification codes.
    private fun accountLabels(): MutableList<String> =
        (prefs.getString("account_labels", "") ?: "").split("\n").filter { it.isNotBlank() }.distinct().toMutableList()

    private fun showAccountManager() {
        val labels = accountLabels()
        val options = labels + "＋ Add account label"
        AlertDialog.Builder(this).setTitle("Account manager (" + labels.size + ")")
            .setItems(options.toTypedArray()) { _, index ->
                if (index == labels.size) {
                    val input = EditText(this).apply {
                        hint = "Email address / account label"
                        inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                    }
                    AlertDialog.Builder(this).setTitle("Add account label")
                        .setMessage("Only the address/label is saved locally. Passwords and verification codes are never requested.")
                        .setView(input).setPositiveButton("Save") { _, _ ->
                            val value = input.text.toString().trim()
                            if (value.isNotBlank() && value !in labels) {
                                labels.add(value)
                                prefs.edit().putString("account_labels", labels.joinToString("\n")).apply()
                            }
                            showAccountManager()
                        }.setNegativeButton("Cancel", null).show()
                } else {
                    AlertDialog.Builder(this).setTitle(labels[index])
                        .setItems(arrayOf("Open Google account sign-in", "Remove saved label")) { _, action ->
                            if (action == 0) newTab("https://accounts.google.com/") else {
                                labels.removeAt(index)
                                prefs.edit().putString("account_labels", labels.joinToString("\n")).apply()
                                showAccountManager()
                            }
                        }.show()
                }
            }.setPositiveButton("Done", null)
            .setNeutralButton("Google accounts") { _, _ -> newTab("https://accounts.google.com/") }.show()
    }

    private fun showPrivacyDiagnostics() {
        val details = "LOCAL DEVICE DIAGNOSTICS\n\n" +
            "Device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + "\n" +
            "Android: " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")\n" +
            "App version: " + packageManager.getPackageInfo(packageName, 0).versionName + "\n" +
            "Engine: Embedded Mozilla GeckoView\n" +
            "Tracking protection: enabled for each Gecko session\n" +
            "Profile isolation: GeckoSession context IDs\n" +
            "Private sessions: enabled\n\n" +
            "LIMITS\nProfiles separate local browser storage; they do not change your IP address or conceal device/account signals. This screen does not spoof fingerprints. Websites may still observe browser and device characteristics."
        AlertDialog.Builder(this).setTitle("Privacy diagnostics").setMessage(details)
            .setPositiveButton("OK", null).show()
    }

    private fun recordVerificationSignal(url: String) {
        val lower = url.lowercase()
        val category = when {
            lower.contains("challenge") -> "Sign-in challenge page observed"
            lower.contains("captcha") -> "CAPTCHA-related page observed"
            lower.contains("phone") || lower.contains("sms") -> "Phone/SMS-related page observed"
            else -> return
        }
        val old = prefs.getString("verification_events", "").orEmpty()
        val entry = System.currentTimeMillis().toString() + "|" + category
        val rows = (listOf(entry) + old.split("\n").filter { it.contains("|") }).take(50)
        prefs.edit().putString("verification_events", rows.joinToString("\n")).apply()
    }

    private fun showVerificationLog() {
        val rows = prefs.getString("verification_events", "").orEmpty().split("\n").filter { it.contains("|") }
        val message = if (rows.isEmpty()) "No supported verification-related navigation signals have been recorded yet." else
            rows.joinToString("\n\n") { row ->
                val parts = row.split("|", limit = 2)
                val time = parts[0].toLongOrNull()?.let {
                    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(it))
                } ?: "Unknown time"
                time + " • " + parts.getOrElse(1) { "Observed event" }
            }
        AlertDialog.Builder(this).setTitle("Verification event log")
            .setMessage(message)
            .setNeutralButton("Clear log") { _, _ -> prefs.edit().remove("verification_events").apply() }
            .setPositiveButton("Close", null).show()
    }

    private fun showSettings() {
        val details = "Engine: Mozilla GeckoView (embedded)\nTracking protection: enabled in every session\nProfiles: separate Gecko storage contexts\nPrivate tabs: private Gecko sessions\nSearch: " + searchEngine +
            "\nVPN: not included\n\nPrivacy limits: profiles do not change your IP address or hide account/device signals. Private mode does not make you anonymous. Advanced site-permission and full cookie/cache controls are not yet exposed."
        AlertDialog.Builder(this).setTitle("Privacy & settings").setMessage(details)
            .setNeutralButton("Search engine") { _, _ ->
                val engines = arrayOf("Brave", "DuckDuckGo")
                AlertDialog.Builder(this).setTitle("Default search engine")
                    .setSingleChoiceItems(engines, if (searchEngine == "DuckDuckGo") 1 else 0) { dialog, which ->
                        searchEngine = engines[which]; prefs.edit().putString("search_engine", searchEngine).apply(); dialog.dismiss()
                    }.setNegativeButton("Cancel", null).show()
            }.setPositiveButton("OK", null).show()
    }

    private fun persistLists() {
        prefs.edit().putString("history", history.distinct().take(100).joinToString("\n"))
            .putString("bookmarks", bookmarks.distinct().joinToString("\n")).apply()
    }

    private fun refresh() {
        tabsButton.text = "Tabs " + tabs.size
        profileButton.text = profileName.take(9)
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
