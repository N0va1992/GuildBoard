package com.example.guildboard

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton

class GamesListFragment : Fragment() {

    private lateinit var rvEvents: RecyclerView
    private lateinit var etSearch: EditText
    private lateinit var btnCreateEvent: ExtendedFloatingActionButton
    private lateinit var chipGroup: ChipGroup
    private lateinit var tvEventsCount: TextView
    private lateinit var layoutEmpty: LinearLayout
    private lateinit var tvEmptyTitle: TextView
    private lateinit var tvEmptySubtitle: TextView
    private lateinit var adapter: EventAdapter
    private lateinit var dbHelper: GuildBoardDbHelper

    private var allEvents: MutableList<GameEvent> = mutableListOf()
    private var currentFilterId = R.id.chipAll

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_games_list, container, false)

        dbHelper = (activity as? MainActivity)?.getDbHelper() ?: GuildBoardDbHelper(requireContext())
        rvEvents = view.findViewById(R.id.rvGameEvents)
        etSearch = view.findViewById(R.id.etSearchGame)
        btnCreateEvent = view.findViewById(R.id.btnCreateEvent)
        chipGroup = view.findViewById(R.id.chipGroupCategories)
        tvEventsCount = view.findViewById(R.id.tvEventsCount)
        layoutEmpty = view.findViewById(R.id.layoutEmptyEvents)
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle)
        tvEmptySubtitle = view.findViewById(R.id.tvEmptySubtitle)

        val currentUser = (activity as? MainActivity)?.getCurrentUser()
        val canOrganize = currentUser != null &&
            (currentUser.roleAndLevel.contains("Organizator", ignoreCase = true) ||
                currentUser.roleAndLevel.contains("Mistrz Gry", ignoreCase = true))
        btnCreateEvent.visibility = if (canOrganize) View.VISIBLE else View.GONE

        btnCreateEvent.setOnClickListener {
            val dialog = CreateEventDialogFragment.newInstance()
            dialog.show(childFragmentManager, CreateEventDialogFragment.TAG)
        }

        view.findViewById<Button>(R.id.btnClearFilters).setOnClickListener {
            etSearch.setText("")
            chipGroup.check(R.id.chipAll)
        }

        loadDataFromDatabase()
        setupRecyclerView()
        setupFilters()
        setupSearch()
        filterEvents()

        return view
    }

    override fun onResume() {
        super.onResume()
        refreshEvents()
    }

    fun refreshEvents() {
        loadDataFromDatabase()
        if (::adapter.isInitialized) {
            filterEvents()
        }
    }

    private fun loadDataFromDatabase() {
        val currentUser = (activity as? MainActivity)?.getCurrentUser()
        allEvents = dbHelper.getAllGameEvents(currentUser?.id).toMutableList()
    }

    private fun setupRecyclerView() {
        adapter = EventAdapter(
            events = allEvents,
            onJoinClick = { event ->
                val mainActivity = activity as? MainActivity
                val currentUser = mainActivity?.getCurrentUser()
                if (currentUser != null) {
                    val dialog = JoinEventDialogFragment.newInstance(
                        id = event.id.toLong(),
                        title = event.title,
                        role = event.userEventRole,
                        commitment = event.userCommitment,
                        // pełny stół = tylko obserwacja, chyba że ktoś już ma miejsce
                        observerOnly = event.currentSeats >= event.maxSeats &&
                            (!event.isJoined || event.userCommitment == "Tylko obserwuję")
                    )
                    dialog.show(childFragmentManager, JoinEventDialogFragment.TAG)
                } else {
                    Toast.makeText(requireContext(), "Zaloguj się, aby dołączyć do stołu.", Toast.LENGTH_SHORT).show()
                    mainActivity?.showLoginDialog()
                }
            },
            onOpenChatClick = { event ->
                val mainActivity = activity as? MainActivity
                if (mainActivity?.isUserLoggedIn() == true) {
                    mainActivity.selectChatTab()
                } else {
                    Toast.makeText(requireContext(), "Czat stołu jest dostępny po zalogowaniu.", Toast.LENGTH_SHORT).show()
                    mainActivity?.showLoginDialog()
                }
            }
        )

        rvEvents.layoutManager = LinearLayoutManager(requireContext())
        rvEvents.adapter = adapter

        // zwijamy fab przy scrollu w dół
        rvEvents.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 6 && btnCreateEvent.isExtended) btnCreateEvent.shrink()
                else if (dy < -6 && !btnCreateEvent.isExtended) btnCreateEvent.extend()
            }
        })
    }

    private fun setupFilters() {
        val mineChip = chipGroup.findViewById<View>(R.id.chipMine)
        mineChip.visibility = if ((activity as? MainActivity)?.isUserLoggedIn() == true) View.VISIBLE else View.GONE

        chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            currentFilterId = checkedIds.firstOrNull() ?: R.id.chipAll
            filterEvents()
        }
    }

    private fun setupSearch() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterEvents()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        etSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val imm = ContextCompat.getSystemService(requireContext(), InputMethodManager::class.java)
                imm?.hideSoftInputFromWindow(v.windowToken, 0)
                v.clearFocus()
                true
            } else false
        }
    }

    private fun filterEvents() {
        val query = etSearch.text.toString().trim().lowercase()
        val filtered = allEvents.filter { event ->
            val matchesCategory = when (currentFilterId) {
                R.id.chipBoardgames -> event.category == "Planszówki"
                R.id.chipRpg -> event.category == "Sesje RPG"
                R.id.chipTournaments -> event.category == "Turnieje"
                R.id.chipMine -> event.isJoined
                else -> true
            }

            val matchesQuery = query.isEmpty() || listOf(
                event.title, event.description, event.city, event.address, event.organizerNick
            ).any { it.lowercase().contains(query) }

            matchesCategory && matchesQuery
        }

        adapter.updateEvents(filtered)
        updateHeaderAndEmptyState(filtered.size)
    }

    private fun updateHeaderAndEmptyState(count: Int) {
        val freeTables = allEvents.count { it.currentSeats < it.maxSeats }
        tvEventsCount.text = when {
            allEvents.isEmpty() -> "Nie ma jeszcze żadnych spotkań"
            else -> "${UiUtils.plural(allEvents.size, "spotkanie", "spotkania", "spotkań")} • $freeTables z wolnymi miejscami"
        }

        val isEmpty = count == 0
        layoutEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
        rvEvents.visibility = if (isEmpty) View.GONE else View.VISIBLE
        if (isEmpty) {
            if (allEvents.isEmpty()) {
                tvEmptyTitle.text = "Tablica jest pusta"
                tvEmptySubtitle.text = "Bądź pierwszy i zorganizuj spotkanie dla swojej ekipy."
            } else if (currentFilterId == R.id.chipMine && etSearch.text.isBlank()) {
                tvEmptyTitle.text = "Nie należysz jeszcze do żadnego stołu"
                tvEmptySubtitle.text = "Przejrzyj wszystkie spotkania i dołącz do gry."
            } else {
                tvEmptyTitle.text = "Brak pasujących stołów"
                tvEmptySubtitle.text = "Zmień filtr lub wyszukiwaną frazę."
            }
        }
    }
}
