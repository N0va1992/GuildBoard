package com.example.guildboard

import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    companion object {
        private const val KEY_USER_ID = "current_user_id"
    }

    private lateinit var btnLogin: ImageButton
    private lateinit var btnMenu: ImageButton
    private lateinit var tvHeaderTitle: TextView
    private lateinit var tvHeaderSubtitle: TextView
    private lateinit var tvHeaderAvatar: TextView
    private lateinit var bottomNavigationView: BottomNavigationView

    private lateinit var dbHelper: GuildBoardDbHelper
    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // motyw ustawiamy przed super.onCreate, inaczej miga
        ThemeManager.applySaved(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        dbHelper = GuildBoardDbHelper(this)
        // po zmianie motywu activity tworzy się od nowa, więc odzyskujemy usera
        savedInstanceState?.getLong(KEY_USER_ID, -1L)?.takeIf { it > 0 }?.let { id ->
            currentUser = dbHelper.getUserById(id)
        }

        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            // przy fizycznej klawiaturze ime jest prawie 0, wtedy nic nie zmieniamy
            val keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime()) &&
                ime.bottom > systemBars.bottom
            // gdy klawiatura jest otwarta chowamy dolne menu, żeby nie zasłaniała pola w czacie
            findViewById<View>(R.id.bottomNavigationView).visibility =
                if (keyboardVisible) View.GONE else View.VISIBLE
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                if (keyboardVisible) maxOf(ime.bottom, systemBars.bottom) else 0
            )
            insets
        }

        btnLogin = findViewById(R.id.btnLogin)
        btnMenu = findViewById(R.id.btnMenu)
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        tvHeaderSubtitle = findViewById(R.id.tvHeaderSubtitle)
        tvHeaderAvatar = findViewById(R.id.tvHeaderAvatar)
        updateHeader()
        bottomNavigationView = findViewById(R.id.bottomNavigationView)

        // niezalogowany -> logowanie, zalogowany -> profil
        btnLogin.setOnClickListener {
            if (isUserLoggedIn()) {
                bottomNavigationView.selectedItemId = R.id.nav_profile
            } else {
                showLoginDialog()
            }
        }

        setupThemeToggle()

        // klik w logo wraca do listy gier
        findViewById<View>(R.id.brandArea).setOnClickListener { goToGamesHome() }

        // Przycisk w prawym górnym rogu: Menu rozwijane
        btnMenu.setOnClickListener { view ->
            showTopMenu(view)
        }

        // Dolne menu nawigacyjne z 5 zakładkami
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_games -> {
                    loadFragment(GamesListFragment())
                    true
                }
                R.id.nav_guild -> {
                    loadFragment(GuildsFragment())
                    true
                }
                R.id.nav_chat -> {
                    loadFragment(ChatFragment())
                    true
                }
                R.id.nav_players -> {
                    loadFragment(PlayersFragment())
                    true
                }
                R.id.nav_profile -> {
                    loadFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }

        // Ekran startowy: Lista gier
        if (savedInstanceState == null) {
            bottomNavigationView.selectedItemId = R.id.nav_games
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    // Wyświetla rozwijane menu w prawym górnym rogu z ciemnym tłem
    private fun showTopMenu(view: View) {
        val wrapper = ContextThemeWrapper(this, R.style.CustomPopupMenuTheme)
        val popupMenu = PopupMenu(wrapper, view)
        popupMenu.menuInflater.inflate(R.menu.top_overflow_menu, popupMenu.menu)

        // Ustawienie białego koloru tekstu dla elementów menu
        for (i in 0 until popupMenu.menu.size()) {
            val item = popupMenu.menu.getItem(i)
            val span = SpannableString(item.title)
            span.setSpan(ForegroundColorSpan(ContextCompat.getColor(this, R.color.text_white)), 0, span.length, 0)
            item.title = span
        }

        popupMenu.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.menu_theme -> {
                    showThemeDialog()
                    true
                }
                R.id.menu_logout -> {
                    performLogout()
                    true
                }
                R.id.menu_about -> {
                    showAboutDialog()
                    true
                }
                R.id.menu_exit -> {
                    Toast.makeText(this, "Zamykanie aplikacji...", Toast.LENGTH_SHORT).show()
                    finishAffinity()
                    true
                }
                else -> false
            }
        }
        popupMenu.show()
    }

    fun showLoginDialog() {
        val dialog = LoginDialogFragment.newInstance()
        dialog.show(supportFragmentManager, LoginDialogFragment.TAG)
    }

    fun showAboutDialog() {
        val dialog = AboutDialogFragment.newInstance()
        dialog.show(supportFragmentManager, AboutDialogFragment.TAG)
    }

    // Powrót z dialogu po udanym logowaniu / rejestracji
    fun onUserAuthenticated(user: User) {
        currentUser = user
        updateHeader()
        Toast.makeText(this, "Zalogowano jako: ${user.nickname}", Toast.LENGTH_SHORT).show()

        // Odświeżenie obecnego widoku
        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
        if (currentFragment != null) {
            loadFragment(currentFragment::class.java.getDeclaredConstructor().newInstance())
        }
    }

    fun performLogout() {
        if (currentUser == null) {
            Toast.makeText(this, "Nie jesteś zalogowany.", Toast.LENGTH_SHORT).show()
            return
        }
        currentUser = null
        updateHeader()
        Toast.makeText(this, "Wylogowano pomyślnie.", Toast.LENGTH_SHORT).show()

        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
        if (currentFragment != null) {
            loadFragment(currentFragment::class.java.getDeclaredConstructor().newInstance())
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        currentUser?.let { outState.putLong(KEY_USER_ID, it.id) }
    }

    // w ciemnym trybie słoneczko, w jasnym księżyc
    private fun setupThemeToggle() {
        val btnTheme = findViewById<ImageButton>(R.id.btnThemeToggle)
        val isNight = ThemeManager.isNightActive(this)
        btnTheme.setImageResource(if (isNight) R.drawable.ic_light_mode else R.drawable.ic_dark_mode)
        btnTheme.contentDescription = if (isNight) "Włącz tryb jasny" else "Włącz tryb ciemny"
        btnTheme.setOnClickListener {
            ThemeManager.setMode(
                this,
                if (ThemeManager.isNightActive(this)) ThemeManager.Mode.LIGHT else ThemeManager.Mode.DARK
            )
        }
    }

    private fun showThemeDialog() {
        val modes = ThemeManager.Mode.entries
        val current = modes.indexOf(ThemeManager.getMode(this))
        MaterialAlertDialogBuilder(this)
            .setTitle("Motyw aplikacji")
            .setSingleChoiceItems(modes.map { it.label }.toTypedArray(), current) { dialog, which ->
                dialog.dismiss()
                if (which != current) ThemeManager.setMode(this, modes[which])
            }
            .setNegativeButton("Anuluj", null)
            .show()
    }

    // powitanie i inicjały w górnym pasku
    fun updateHeader() {
        val user = currentUser
        if (user != null) {
            tvHeaderSubtitle.text = "Witaj, ${user.nickname} • ${user.city}"
            tvHeaderAvatar.text = UiUtils.initials(user.nickname)
            tvHeaderAvatar.visibility = View.VISIBLE
            btnLogin.setImageDrawable(null)
            btnLogin.contentDescription = "Mój profil"
        } else {
            tvHeaderSubtitle.text = "Witaj, Gość • zaloguj się, aby dołączać do gier"
            tvHeaderAvatar.visibility = View.GONE
            btnLogin.setImageResource(R.drawable.ic_login)
            btnLogin.contentDescription = "Zaloguj się"
        }
    }

    // jak już jesteśmy na grach to przeładowujemy ekran (reset filtrów)
    private fun goToGamesHome() {
        if (bottomNavigationView.selectedItemId == R.id.nav_games) {
            loadFragment(GamesListFragment())
        } else {
            bottomNavigationView.selectedItemId = R.id.nav_games
        }
    }

    fun selectChatTab() {
        if (bottomNavigationView.selectedItemId == R.id.nav_chat) {
            loadFragment(ChatFragment())
        } else {
            bottomNavigationView.selectedItemId = R.id.nav_chat
        }
    }

    fun getDbHelper(): GuildBoardDbHelper = dbHelper

    fun getCurrentUser(): User? = currentUser

    fun getCurrentUserNick(): String = currentUser?.nickname ?: "Gość"

    fun isUserLoggedIn(): Boolean = currentUser != null
}