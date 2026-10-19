package io.github.capsulelabz.keecapsule

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.isVisible
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import io.github.capsulelabz.keecapsule.data.util.AppPreferences
import io.github.capsulelabz.keecapsule.ui.bottombar.AppBottomBar
import io.github.capsulelabz.keecapsule.ui.bottombar.BottomBarTab
import io.github.capsulelabz.keecapsule.ui.bottombar.CreateAction
import io.github.capsulelabz.keecapsule.ui.bottombar.CreateDrawer
import io.github.capsulelabz.keecapsule.ui.home.HomeFragment
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsulelabz.keecapsule.ui.util.applySecureFlag
import io.github.capsulelabz.keecapsule.ui.vault.VaultViewModel

class MainActivity : AppCompatActivity() {
    // Same instance the fragments get through activityViewModels().
    private val vaultViewModel: VaultViewModel by viewModels()

    private lateinit var navHost: NavHostFragment
    private val navController: NavController get() = navHost.navController

    // Bottom bar state, read by the compositions below.
    private var barVisible by mutableStateOf(false)
    private var vaultOpen by mutableStateOf(false)
    private var selectedTab by mutableStateOf(BottomBarTab.Main)
    private var addEnabled by mutableStateOf(true)
    private var barHeightPx by mutableIntStateOf(0)

    // Create drawer state. Its target is true while open, including during the open animation.
    private lateinit var createState: MutableTransitionState<Boolean>
    private var createLocation by mutableStateOf("")
    private lateinit var createDrawerView: ComposeView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The drawer is part of this window, so it is covered too.
        window.applySecureFlag()
        setContentView(R.layout.activity_main)

        navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        // Drawer first: the bar's destination listener runs at once and may close it.
        setupCreateDrawer(reopen = savedInstanceState?.getBoolean(KEY_CREATE_OPEN) == true)
        setupBottomBar()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_CREATE_OPEN, createState.targetState)
    }

    override fun onStart() {
        super.onStart()
        vaultViewModel.onAppForegrounded(SystemClock.elapsedRealtime())
        leaveVaultIfLocked()
    }

    override fun onStop() {
        super.onStop()
        // A rotation recreates the activity; it is not a trip to the background.
        if (!isChangingConfigurations) {
            vaultViewModel.onAppBackgrounded(SystemClock.elapsedRealtime(), AppPreferences.lockDelay(this).millis)
        }
    }

    /**
     * Returns to Home when the vault locked itself while a vault screen was open. Settings stays
     * where it is: it shows no vault data, and going back from it reaches Home through the
     * vault screen.
     */
    private fun leaveVaultIfLocked() {
        if (vaultViewModel.isUnlocked) return
        vaultOpen = false
        val current = navController.currentDestination?.id
        if (current == R.id.settingsFragment || current == R.id.homeFragment) return
        closeCreateDrawer()
        navController.popBackStack(R.id.homeFragment, false)
    }

    private fun setupBottomBar() {
        // The screens the bar's tabs lead to. Anything else, such as entry details, hides it.
        val tabDestinations = setOf(R.id.homeFragment, R.id.vaultFragment, R.id.settingsFragment)

        // Called immediately with the current destination too, so this also restores the bar
        // after a rotation. Unlocking and locking always navigate, so the vault state read
        // here is never stale.
        navController.addOnDestinationChangedListener { _, destination, _ ->
            barVisible = destination.id in tabDestinations
            vaultOpen = vaultViewModel.isUnlocked
            selectedTab = if (destination.id == R.id.settingsFragment) BottomBarTab.Settings else BottomBarTab.Main
            if (!barVisible) closeCreateDrawer()
        }

        // No creating while a save is still being written to the file.
        vaultViewModel.isSaving.observe(this) { isSaving ->
            addEnabled = isSaving != true
        }

        // Cleared by every lock, including one that waited for a save to finish.
        vaultViewModel.currentGroup.observe(this) { group ->
            if (group == null) leaveVaultIfLocked()
        }

        val bottomBar = findViewById<ComposeView>(R.id.bottom_bar)
        // Let the drawer's view see the keyboard's insets as well (Android 10 and older stop
        // handing insets to later views once one view has consumed them).
        bottomBar.consumeWindowInsets = false
        bottomBar.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ -> barHeightPx = view.height }
        bottomBar.setContent {
            KeeCapsuleTheme {
                if (barVisible) {
                    AppBottomBar(
                        vaultOpen = vaultOpen,
                        selected = selectedTab,
                        addEnabled = addEnabled,
                        addOpen = createState.targetState,
                        onMainClick = {
                            closeCreateDrawer()
                            navController.popBackStack(
                                if (vaultOpen) R.id.vaultFragment else R.id.homeFragment,
                                false,
                            )
                        },
                        onAddClick = {
                            if (createState.targetState) closeCreateDrawer() else openCreateDrawer()
                        },
                        onSettingsClick = {
                            closeCreateDrawer()
                            when (navController.currentDestination?.id) {
                                R.id.homeFragment -> navController.navigate(
                                    R.id.action_homeFragment_to_settingsFragment,
                                )

                                R.id.vaultFragment -> navController.navigate(
                                    R.id.action_vaultFragment_to_settingsFragment,
                                )
                                // Already on Settings: nothing to do.
                            }
                        },
                    )
                }
            }
        }
    }

    private fun setupCreateDrawer(reopen: Boolean) {
        // Reopened after a rotation without replaying the slide.
        createState = MutableTransitionState(reopen)
        if (reopen) createLocation = currentLocationLabel()

        createDrawerView = findViewById(R.id.create_drawer)
        createDrawerView.consumeWindowInsets = false
        createDrawerView.isVisible = reopen
        createDrawerView.setContent {
            KeeCapsuleTheme {
                CreateDrawer(
                    visibleState = createState,
                    barHeight = with(LocalDensity.current) { barHeightPx.toDp() },
                    vaultOpen = vaultOpen,
                    location = createLocation,
                    onAction = { action, groupName ->
                        closeCreateDrawer()
                        onCreateAction(action, groupName)
                    },
                    onClose = ::closeCreateDrawer,
                    onHidden = { createDrawerView.isVisible = false },
                )
            }
        }
    }

    private fun openCreateDrawer() {
        createLocation = currentLocationLabel()
        createDrawerView.isVisible = true
        createState.targetState = true
    }

    private fun closeCreateDrawer() {
        createState.targetState = false
    }

    private fun currentLocationLabel(): String =
        if (vaultViewModel.isUnlocked) vaultViewModel.currentLocationLabel() else ""

    /**
     * Carries out a choice from the create drawer. The drawer can be opened from Settings, so
     * each action first returns to the screen it belongs to.
     */
    private fun onCreateAction(action: CreateAction, groupName: String?) {
        val onSettings = navController.currentDestination?.id == R.id.settingsFragment
        when (action) {
            CreateAction.NewEntry -> {
                if (onSettings) navController.popBackStack(R.id.vaultFragment, false)
                if (navController.currentDestination?.id == R.id.vaultFragment) {
                    vaultViewModel.selectEntry(null)
                    navController.navigate(R.id.action_vaultFragment_to_entryDetailsFragment)
                }
            }

            CreateAction.NewGroup -> {
                if (onSettings) navController.popBackStack(R.id.vaultFragment, false)
                groupName?.let { vaultViewModel.addGroup(this, it) }
            }

            CreateAction.NewDatabase, CreateAction.OpenDatabase -> {
                if (onSettings) navController.popBackStack(R.id.homeFragment, false)
                // Home owns the system file pickers. The request is held until Home is started.
                val request = Bundle().apply { putString(HomeFragment.FILE_ACTION, action.name) }
                navHost.childFragmentManager.setFragmentResult(HomeFragment.FILE_ACTION_REQUEST_KEY, request)
            }
        }
    }

    private companion object {
        const val KEY_CREATE_OPEN = "create_drawer_open"
    }
}
