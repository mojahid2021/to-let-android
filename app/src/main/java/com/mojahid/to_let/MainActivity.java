package com.mojahid.to_let;

import android.app.Dialog;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.splashscreen.SplashScreenViewProvider;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.FlatPayloadDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.repository.AuthResult;
import com.mojahid.to_let.ui.AppNavigator;
import com.mojahid.to_let.ui.auth.ForgotPasswordFragment;
import com.mojahid.to_let.ui.auth.LoginFragment;
import com.mojahid.to_let.ui.auth.RegisterFragment;
import com.mojahid.to_let.ui.auth.VerifyOtpFragment;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.FullBleedStatusBar;
import com.mojahid.to_let.ui.common.NavDrawerView;
import com.mojahid.to_let.ui.dashboard.DashboardFragment;
import com.mojahid.to_let.ui.dashboard.SectionFragment;
import com.mojahid.to_let.ui.engagement.ReviewsReceivedFragment;
import com.mojahid.to_let.ui.engagement.SavedSearchesFragment;
import com.mojahid.to_let.ui.info.ContactFragment;
import com.mojahid.to_let.ui.info.InfoPage;
import com.mojahid.to_let.ui.info.InfoPageFragment;
import com.mojahid.to_let.ui.landlord.ApplicationReviewFragment;
import com.mojahid.to_let.ui.landlord.BuildingEditorFragment;
import com.mojahid.to_let.ui.landlord.FlatEditorFragment;
import com.mojahid.to_let.ui.landlord.LandlordSummaryFragment;
import com.mojahid.to_let.ui.announcements.AnnouncementsFragment;
import com.mojahid.to_let.ui.notifications.NotificationsFragment;
import com.mojahid.to_let.ui.messages.ChatFragment;
import com.mojahid.to_let.ui.neighborhoods.NeighborhoodDetailFragment;
import com.mojahid.to_let.ui.neighborhoods.NeighborhoodsFragment;
import com.mojahid.to_let.ui.profile.AccountDataFragment;
import com.mojahid.to_let.ui.profile.BecomeLandlordFragment;
import com.mojahid.to_let.ui.profile.ChangePasswordFragment;
import com.mojahid.to_let.ui.profile.EditProfileFragment;
import com.mojahid.to_let.ui.shell.MainShellFragment;
import com.mojahid.to_let.ui.splash.SplashOverlayView;
import com.mojahid.to_let.ui.tenant.applications.ApplicationDetailFragment;
import com.mojahid.to_let.ui.tenant.applications.ApplyFlatFragment;
import com.mojahid.to_let.ui.tenant.building.BuildingDetailFragment;
import com.mojahid.to_let.ui.tenant.flat.FlatDetailFragment;
import com.mojahid.to_let.ui.tenant.search.SearchResultsFragment;
import com.mojahid.to_let.ui.tenant.visits.BookVisitFragment;

import java.util.List;

public class MainActivity extends AppCompatActivity implements AppNavigator {

    private static final String TAG_MAIN_SHELL = "main_shell";
    private static final String STATE_PENDING_ACCOUNT = "state_pending_account";

    private DrawerLayout drawerLayout;
    private NavDrawerView navDrawerView;
    private View fragmentContainer;
    private SplashOverlayView splashOverlay;
    private OnBackPressedCallback rootExitBackCallback;
    private OnBackPressedCallback drawerBackCallback;
    @Nullable
    private Dialog exitDialog;
    private boolean pendingAccountAfterLogin = false;
    private boolean splashActive = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            pendingAccountAfterLogin = savedInstanceState.getBoolean(STATE_PENDING_ACCOUNT, false);
        }
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        drawerLayout = findViewById(R.id.drawer_layout);
        navDrawerView = findViewById(R.id.nav_drawer_view);
        fragmentContainer = findViewById(R.id.fragment_container);
        splashOverlay = findViewById(R.id.splash_overlay);
        View toastOverlayContainer = findViewById(R.id.toast_overlay_container);

        if (savedInstanceState == null && splashOverlay != null) {
            splashActive = true;
            splashOverlay.setVisibility(View.VISIBLE);
            splashOverlay.setListener(new SplashOverlayView.Listener() {
                @Override
                public void onSplashExitStarted() {
                    splashActive = false;
                    syncDrawerLockMode();
                    syncSystemBarsForCurrentFragment();
                }

                @Override
                public void onSplashFinished() {
                    splashActive = false;
                    syncDrawerLockMode();
                    syncSystemBarsForCurrentFragment();
                }
            });
            splashScreen.setOnExitAnimationListener(provider -> {
                provider.remove();
                if (splashOverlay != null) {
                    splashOverlay.startIfNotStarted();
                }
            });
            splashOverlay.postDelayed(() -> {
                if (splashOverlay != null) {
                    splashOverlay.startIfNotStarted();
                }
            }, 140L);
        } else {
            if (splashOverlay != null) {
                splashOverlay.setVisibility(View.GONE);
            }
            splashScreen.setOnExitAnimationListener(SplashScreenViewProvider::remove);
        }
        configureSystemBarsAppearance();

        drawerLayout.setScrimColor(0x66002D3A);
        drawerLayout.setDrawerElevation(0f);

        final int drawerBaseTop = navDrawerView.getPaddingTop();
        final int drawerBaseBottom = navDrawerView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(drawerLayout, (v, insets) -> {
            Insets contentInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            int topPadding = isContainerFullBleed() ? 0 : contentInsets.top;
            fragmentContainer.setPadding(contentInsets.left, topPadding, contentInsets.right, contentInsets.bottom);

            Insets barInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            toastOverlayContainer.setPadding(barInsets.left, barInsets.top, barInsets.right, barInsets.bottom);
            navDrawerView.setPadding(
                    barInsets.left,
                    drawerBaseTop + barInsets.top,
                    0,
                    drawerBaseBottom + barInsets.bottom
            );
            return insets;
        });

        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentStarted(@NonNull FragmentManager fm, @NonNull Fragment f) {
                        if (f.getId() == R.id.fragment_container || f.getId() == R.id.shell_content_container) {
                            syncSystemBarsForCurrentFragment();
                        }
                    }
                },
                true
        );

        rootExitBackCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (splashActive) {
                    return;
                }
                showExitConfirmationDialog();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, rootExitBackCallback);

        drawerBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                closeDrawerIfOpen();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, drawerBackCallback);

        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerStateChanged(int newState) {
                if (newState == DrawerLayout.STATE_DRAGGING || newState == DrawerLayout.STATE_SETTLING) {
                    if (!drawerLayout.isDrawerOpen(GravityCompat.START)) {
                        bindDrawerMenu();
                    }
                }
            }

            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(true);
                bindDrawerMenu();
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(false);
            }
        });

        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            if (getSupportFragmentManager().getBackStackEntryCount() == 0
                    && !((ToLetApplication) getApplication()).getSessionManager().hasToken()) {
                pendingAccountAfterLogin = false;
            }
            syncDrawerLockMode();
            syncSystemBarsForCurrentFragment();
        });

        ToLetApplication app = (ToLetApplication) getApplication();
        app.getSessionEventBus().getSessionExpired().observe(this, event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null && !msg.isEmpty()) {
                CustomToast.showWarning(
                        this,
                        getString(R.string.toast_session_expired_title),
                        msg
                );
                navigateToLogin(msg);
            }
        });
        app.getSessionEventBus().getSessionVersion().observe(this, version -> {
            if (version != null && version > 0
                    && drawerLayout != null
                    && drawerLayout.isDrawerOpen(GravityCompat.START)) {
                bindDrawerMenu();
            }
        });

        // Public-first, like the website: Home is always the first screen. Sign-in is pushed on demand.
        if (savedInstanceState == null) {
            navigateToMainShell();
        }
        syncDrawerLockMode();
    }

    @Override
    public void openDrawerMenu() {
        if (drawerLayout == null) return;
        bindDrawerMenu();
        drawerLayout.openDrawer(GravityCompat.START);
    }

    private void closeDrawerIfOpen() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        }
    }

    private void bindDrawerMenu() {
        if (navDrawerView == null) return;
        ToLetApplication app = (ToLetApplication) getApplication();
        Fragment shell = getSupportFragmentManager().findFragmentByTag(TAG_MAIN_SHELL);
        if (!(shell instanceof MainShellFragment)) {
            shell = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        }
        int activeTab = (shell instanceof MainShellFragment)
                ? ((MainShellFragment) shell).getCurrentTab()
                : MainShellFragment.TAB_HOME;
        navDrawerView.bind(app.getSessionManager(), activeTab, this, this::closeDrawerIfOpen);
    }

    private void syncDrawerLockMode() {
        if (drawerLayout == null) return;
        boolean hasBackStack = getSupportFragmentManager().getBackStackEntryCount() > 0;
        boolean atRoot = !splashActive && !hasBackStack;
        drawerLayout.setDrawerLockMode(atRoot
                ? DrawerLayout.LOCK_MODE_UNLOCKED
                : DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
        if (!atRoot) {
            closeDrawerIfOpen();
        }
        if (rootExitBackCallback != null) {
            rootExitBackCallback.setEnabled(!hasBackStack);
        }
    }

    private void showExitConfirmationDialog() {
        if (isFinishing() || isDestroyed()) return;
        if (exitDialog != null && exitDialog.isShowing()) return;

        Dialog dialog = new Dialog(this, R.style.ToLetCustomDialog);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_exit_app);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();
        if (window != null) {
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int maxWidthPx = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 360f, getResources().getDisplayMetrics());
            int dialogWidth = Math.min((int) (screenWidth * 0.88f), maxWidthPx);
            window.setLayout(dialogWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.dimAmount = 0.45f;
            window.setAttributes(lp);
        }

        View btnStay = dialog.findViewById(R.id.btn_exit_stay);
        View btnConfirm = dialog.findViewById(R.id.btn_exit_confirm);
        if (btnStay != null) {
            btnStay.setOnClickListener(v -> dialog.dismiss());
        }
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                dialog.dismiss();
                finish();
            });
        }

        dialog.setOnDismissListener(d -> {
            if (exitDialog == d) {
                exitDialog = null;
            }
        });
        exitDialog = dialog;
        dialog.show();
    }

    @Override
    protected void onDestroy() {
        if (exitDialog != null && exitDialog.isShowing()) {
            exitDialog.dismiss();
        }
        exitDialog = null;
        super.onDestroy();
    }

    private void dismissSplashIfActive() {
        if (!splashActive) return;
        splashActive = false;
        if (splashOverlay != null) {
            splashOverlay.cancelAndHideImmediately();
        }
        syncDrawerLockMode();
        syncSystemBarsForCurrentFragment();
    }

    @Override
    public void navigateToLogin(@Nullable String infoMessage) {
        dismissSplashIfActive();
        closeDrawerIfOpen();
        if (infoMessage != null && !infoMessage.isEmpty()) {
            clearBackStack();
            ensureShellRoot();
        }
        pushFragment(LoginFragment.newInstance(infoMessage));
    }

    @Override
    public void navigateToRegister() {
        pushFragment(RegisterFragment.newInstance());
    }

    @Override
    public void navigateToVerifyOtp(@NonNull String phone, @Nullable String infoMessage, boolean startCooldown) {
        pushFragment(VerifyOtpFragment.newInstance(phone, infoMessage, startCooldown));
    }

    @Override
    public void navigateToForgotPassword() {
        pushFragment(ForgotPasswordFragment.newInstance());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_PENDING_ACCOUNT, pendingAccountAfterLogin);
    }

    /** After signing in, open Account if that triggered login; otherwise return to the caller. */
    @Override
    public void navigateToProfile() {
        FragmentManager fm = getSupportFragmentManager();
        if (pendingAccountAfterLogin) {
            pendingAccountAfterLogin = false;
            switchShellTab(MainShellFragment.TAB_ACCOUNT);
        } else if (fm.getBackStackEntryCount() > 0) {
            while (fm.getBackStackEntryCount() > 0) {
                Fragment top = fm.findFragmentById(R.id.fragment_container);
                if (top instanceof LoginFragment
                        || top instanceof RegisterFragment
                        || top instanceof VerifyOtpFragment
                        || top instanceof ForgotPasswordFragment) {
                    fm.popBackStackImmediate();
                } else {
                    break;
                }
            }
        } else {
            switchShellTab(MainShellFragment.TAB_ACCOUNT);
        }
        refreshSessionPermissionsSilently();
    }

    @Override
    public void navigateToMainShell() {
        clearBackStack();
        replaceRoot(MainShellFragment.newInstance(), TAG_MAIN_SHELL);
        syncDrawerLockMode();
        refreshSessionPermissionsSilently();
    }

    private void refreshSessionPermissionsSilently() {
        ToLetApplication app = (ToLetApplication) getApplication();
        if (!app.getSessionManager().hasToken()) {
            return;
        }
        app.getAuthRepository().fetchMe(result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (result.getStatus() == AuthResult.Status.UNAUTHORIZED) {
                String msg = result.getMessage().isEmpty()
                        ? getString(R.string.session_expired_message)
                        : result.getMessage();
                CustomToast.showWarning(
                        this,
                        getString(R.string.toast_session_expired_title),
                        msg
                );
                navigateToLogin(msg);
            }
        });
    }

    @Override
    public void switchShellTab(int tabIndex) {
        if (tabIndex == MainShellFragment.TAB_ACCOUNT
                && !((ToLetApplication) getApplication()).getSessionManager().hasToken()) {
            openLoginForAccount();
            return;
        }
        pendingAccountAfterLogin = false;
        closeDrawerIfOpen();
        clearBackStack();
        MainShellFragment shell = findOrAttachMainShell();
        shell.selectTab(tabIndex);
        syncDrawerLockMode();
    }

    @Override
    public void openLoginForAccount() {
        pendingAccountAfterLogin = true;
        navigateToLogin(null);
    }

    @Override
    public void openExploreSearch() {
        pendingAccountAfterLogin = false;
        closeDrawerIfOpen();
        clearBackStack();
        MainShellFragment shell = findOrAttachMainShell();
        shell.openExploreWithSearchFocus();
        syncDrawerLockMode();
    }

    @Override
    public void openSearchResults(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms
    ) {
        pushFragment(SearchResultsFragment.newInstance(city, propertyType, minRent, maxRent, bedrooms));
    }

    @Override
    public void openSearchResults(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms,
            @Nullable java.util.Map<String, String> extras
    ) {
        pushFragment(SearchResultsFragment.newInstance(city, propertyType, minRent, maxRent, bedrooms, extras));
    }

    @Override
    public void openBuildingDetail(@NonNull String propertyId) {
        pushFragment(BuildingDetailFragment.newInstance(propertyId));
    }

    @Override
    public void openFlatDetail(@NonNull PropertyDto property, @NonNull FlatDto flat) {
        pushFragment(FlatDetailFragment.newInstance(property, flat));
    }

    @Override
    public void openNeighborhoods() {
        pushFragment(NeighborhoodsFragment.newInstance());
    }

    @Override
    public void openNeighborhood(@NonNull String slug) {
        pushFragment(NeighborhoodDetailFragment.newInstance(slug));
    }

    @Override
    public void openInfoPage(@NonNull InfoPage page) {
        pushFragment(InfoPageFragment.newInstance(page));
    }

    @Override
    public void openContact() {
        pushFragment(ContactFragment.newInstance());
    }

    @Override
    public void openBookVisit(@NonNull PropertyDto property, @NonNull FlatDto flat) {
        pushFragment(BookVisitFragment.newInstance(property, flat));
    }

    @Override
    public void openApplyFlat(@NonNull PropertyDto property, @NonNull FlatDto initialFlat) {
        pushFragment(ApplyFlatFragment.newInstance(property, initialFlat));
    }

    @Override
    public void openApplicationDetail(@NonNull List<BookingDto> applicationRows) {
        pushFragment(ApplicationDetailFragment.newInstance(applicationRows));
    }

    @Override
    public void openDashboard() {
        pushFragment(DashboardFragment.newInstance());
    }

    @Override
    public void openTourRequests() {
        openDashboardPage(SectionFragment.newInstance(SectionFragment.SECTION_TOURS));
    }

    @Override
    public void openApplications() {
        openDashboardPage(SectionFragment.newInstance(SectionFragment.SECTION_APPLICATIONS));
    }

    @Override
    public void openMyProperties() {
        openDashboardPage(SectionFragment.newInstance(SectionFragment.SECTION_PROPERTIES));
    }

    @Override
    public void openInquiries() {
        openDashboardPage(SectionFragment.newInstance(SectionFragment.SECTION_INQUIRIES));
    }

    @Override
    public void openNotifications() {
        pushFragment(NotificationsFragment.newInstance());
    }

    @Override
    public void openAnnouncements() {
        pushFragment(AnnouncementsFragment.newInstance());
    }

    @Override
    public void openLandlordSummary() {
        pushFragment(LandlordSummaryFragment.newInstance());
    }

    @Override
    public void openBills() {
        openDashboardPage(SectionFragment.newInstance(SectionFragment.SECTION_BILLS));
    }

    @Override
    public void openDeposits() {
        openDashboardPage(SectionFragment.newInstance(SectionFragment.SECTION_DEPOSITS));
    }

    @Override
    public void openMaintenance() {
        openDashboardPage(SectionFragment.newInstance(SectionFragment.SECTION_MAINTENANCE));
    }

    @Override
    public void openChatByThread(
            @NonNull String threadId,
            @NonNull String propertyId,
            @NonNull String propertyTitle
    ) {
        pushFragment(ChatFragment.newInstance(threadId, propertyId, propertyTitle));
    }

    @Override
    public void openChatForProperty(
            @NonNull String propertyId,
            @NonNull String propertyTitle
    ) {
        pushFragment(ChatFragment.newInstance(null, propertyId, propertyTitle));
    }

    @Override
    public void openEditProfile() {
        pushFragment(EditProfileFragment.newInstance());
    }

    @Override
    public void openChangePassword() {
        pushFragment(ChangePasswordFragment.newInstance());
    }

    @Override
    public void openSavedSearches() {
        pushFragment(SavedSearchesFragment.newInstance());
    }

    @Override
    public void openReviewsReceived() {
        pushFragment(ReviewsReceivedFragment.newInstance());
    }

    @Override
    public void openBecomeLandlord() {
        pushFragment(BecomeLandlordFragment.newInstance());
    }

    @Override
    public void openTenantVerification() {
        pushFragment(BecomeLandlordFragment.newTenantInstance());
    }

    @Override
    public void openAccountData() {
        pushFragment(AccountDataFragment.newInstance());
    }

    @Override
    public void openBuildingEditor(@Nullable PropertyDto existingProperty) {
        pushFragment(BuildingEditorFragment.newInstance(existingProperty));
    }

    @Override
    public void openFlatEditorForProperty(@NonNull PropertyDto property, @Nullable FlatDto existingFlat) {
        pushFragment(FlatEditorFragment.newInstanceForProperty(property, existingFlat));
    }

    @Override
    public void openFlatEditorForDraft(int totalFloors, @Nullable FlatPayloadDto existingDraft) {
        pushFragment(FlatEditorFragment.newInstanceForDraft(totalFloors, existingDraft));
    }

    @Override
    public void openFlatEditorForDraft(
            int totalFloors,
            @Nullable FlatPayloadDto existingDraft,
            @Nullable Double initialLat,
            @Nullable Double initialLng
    ) {
        pushFragment(FlatEditorFragment.newInstanceForDraft(totalFloors, existingDraft, initialLat, initialLng));
    }

    @Override
    public void openApplicationReview(@NonNull BookingDto booking) {
        pushFragment(ApplicationReviewFragment.newInstance(booking));
    }

    @Override
    public void openVisitSlots(@NonNull String flatId, @Nullable String label) {
        pushFragment(com.mojahid.to_let.ui.rental.VisitSlotsFragment.newInstance(flatId, label));
    }

    @Override
    public void openFlatActivity(
            @NonNull String flatId, @NonNull String propertyId, @Nullable String label, boolean tours) {
        pushFragment(com.mojahid.to_let.ui.rental.FlatActivityFragment.newInstance(flatId, propertyId, label, tours));
    }

    @Override
    public void openInspections(@NonNull String bookingId, boolean asLandlord) {
        pushFragment(com.mojahid.to_let.ui.rental.InspectionsFragment.newInstance(bookingId, asLandlord));
    }

    @Override
    public void openDocuments(@Nullable String propertyId, @Nullable String bookingId) {
        pushFragment(com.mojahid.to_let.ui.rental.DocumentsFragment.newInstance(propertyId, bookingId));
    }

    @Override
    public void navigateBack() {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack();
        } else {
            navigateToMainShell();
        }
    }

    /** Pushes a dashboard sub-page onto the navigation stack. */
    private void openDashboardPage(@NonNull Fragment page) {
        pushFragment(page);
    }

    @NonNull
    private MainShellFragment findOrAttachMainShell() {
        FragmentManager fm = getSupportFragmentManager();
        Fragment existing = fm.findFragmentByTag(TAG_MAIN_SHELL);
        if (existing instanceof MainShellFragment) {
            return (MainShellFragment) existing;
        }
        Fragment current = fm.findFragmentById(R.id.fragment_container);
        if (current instanceof MainShellFragment) {
            return (MainShellFragment) current;
        }
        MainShellFragment created = MainShellFragment.newInstance();
        fm.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, created, TAG_MAIN_SHELL)
                .commit();
        fm.executePendingTransactions();
        return created;
    }

    private void ensureShellRoot() {
        findOrAttachMainShell();
    }

    private void replaceRoot(@NonNull Fragment fragment, @Nullable String tag) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, fragment, tag)
                .commit();
    }

    private void pushFragment(@NonNull Fragment fragment) {
        closeDrawerIfOpen();
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(
                        android.R.anim.fade_in,
                        android.R.anim.fade_out,
                        android.R.anim.fade_in,
                        android.R.anim.fade_out
                )
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void clearBackStack() {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
    }

    private boolean isContainerFullBleed() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        return current instanceof FullBleedStatusBar || current instanceof MainShellFragment;
    }

    private boolean isStatusBarDarkBackground() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (current instanceof FullBleedStatusBar) {
            return true;
        }
        if (current instanceof MainShellFragment) {
            return ((MainShellFragment) current).getCurrentTabFragment() instanceof FullBleedStatusBar;
        }
        return false;
    }

    private void syncSystemBarsForCurrentFragment() {
        configureSystemBarsAppearance();
        if (drawerLayout == null || fragmentContainer == null) return;
        WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(drawerLayout);
        boolean paddingChanged = false;
        if (rootInsets != null) {
            Insets contentInsets = rootInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime()
            );
            int topPadding = isContainerFullBleed() ? 0 : contentInsets.top;
            if (fragmentContainer.getPaddingLeft() != contentInsets.left
                    || fragmentContainer.getPaddingTop() != topPadding
                    || fragmentContainer.getPaddingRight() != contentInsets.right
                    || fragmentContainer.getPaddingBottom() != contentInsets.bottom) {
                fragmentContainer.setPadding(
                        contentInsets.left,
                        topPadding,
                        contentInsets.right,
                        contentInsets.bottom
                );
                paddingChanged = true;
            }
        }
        if (paddingChanged) {
            ViewCompat.requestApplyInsets(drawerLayout);
        }
    }

    private void configureSystemBarsAppearance() {
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isLightMode = nightModeFlags != Configuration.UI_MODE_NIGHT_YES;
        boolean darkBg = splashActive || isStatusBarDarkBackground();
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(!darkBg && isLightMode);
        insetsController.setAppearanceLightNavigationBars(!splashActive && isLightMode);
    }
}
