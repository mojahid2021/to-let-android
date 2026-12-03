package com.mojahid.to_let;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.mojahid.to_let.data.local.SessionManager;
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
import com.mojahid.to_let.ui.auth.WelcomeFragment;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.landlord.ApplicationReviewFragment;
import com.mojahid.to_let.ui.landlord.BuildingEditorFragment;
import com.mojahid.to_let.ui.landlord.FlatEditorFragment;
import com.mojahid.to_let.ui.messages.ChatFragment;
import com.mojahid.to_let.ui.profile.BecomeLandlordFragment;
import com.mojahid.to_let.ui.profile.ChangePasswordFragment;
import com.mojahid.to_let.ui.profile.EditProfileFragment;
import com.mojahid.to_let.ui.shell.MainShellFragment;
import com.mojahid.to_let.ui.tenant.applications.ApplicationDetailFragment;
import com.mojahid.to_let.ui.tenant.applications.ApplyFlatFragment;
import com.mojahid.to_let.ui.tenant.building.BuildingDetailFragment;
import com.mojahid.to_let.ui.tenant.flat.FlatDetailFragment;
import com.mojahid.to_let.ui.tenant.search.SearchResultsFragment;
import com.mojahid.to_let.ui.tenant.visits.BookVisitFragment;

import java.util.List;

public class MainActivity extends AppCompatActivity implements AppNavigator {

    private static final String TAG_MAIN_SHELL = "main_shell";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        configureSystemBarsAppearance();

        View rootContainer = findViewById(R.id.root_container);
        View fragmentContainer = findViewById(R.id.fragment_container);
        View toastOverlayContainer = findViewById(R.id.toast_overlay_container);
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer, (v, insets) -> {
            Insets contentInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            fragmentContainer.setPadding(contentInsets.left, contentInsets.top, contentInsets.right, contentInsets.bottom);

            Insets barInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            toastOverlayContainer.setPadding(barInsets.left, barInsets.top, barInsets.right, barInsets.bottom);
            return insets;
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

        if (savedInstanceState == null) {
            SessionManager sessionManager = app.getSessionManager();
            if (sessionManager.hasToken()) {
                navigateToMainShell();
            } else {
                navigateToWelcome();
            }
        }
    }

    @Override
    public void navigateToWelcome() {
        clearBackStack();
        replaceRoot(WelcomeFragment.newInstance(), null);
    }

    @Override
    public void navigateToLogin(@Nullable String infoMessage) {
        if (infoMessage != null && !infoMessage.isEmpty()) {
            clearBackStack();
            replaceRoot(WelcomeFragment.newInstance(), null);
            pushFragment(LoginFragment.newInstance(infoMessage));
        } else {
            pushFragment(LoginFragment.newInstance(null));
        }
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
    public void navigateToProfile() {
        navigateToMainShell();
    }

    @Override
    public void navigateToMainShell() {
        clearBackStack();
        replaceRoot(MainShellFragment.newInstance(), TAG_MAIN_SHELL);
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
            } else if (result.isSuccess()) {
                Fragment existing = getSupportFragmentManager().findFragmentByTag(TAG_MAIN_SHELL);
                if (existing instanceof MainShellFragment) {
                    ((MainShellFragment) existing).syncWorkspaceModeFromSession();
                }
            }
        });
    }

    @Override
    public void switchShellTab(int tabIndex) {
        clearBackStack();
        MainShellFragment shell = findOrAttachMainShell();
        shell.selectTab(tabIndex);
    }

    @Override
    public void switchWorkspaceMode(boolean landlordMode) {
        clearBackStack();
        MainShellFragment shell = findOrAttachMainShell();
        shell.setLandlordMode(landlordMode);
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
    public void openBuildingDetail(@NonNull String propertyId) {
        pushFragment(BuildingDetailFragment.newInstance(propertyId));
    }

    @Override
    public void openFlatDetail(@NonNull PropertyDto property, @NonNull FlatDto flat) {
        pushFragment(FlatDetailFragment.newInstance(property, flat));
    }

    @Override
    public void openBookVisit(@NonNull PropertyDto property) {
        pushFragment(BookVisitFragment.newInstance(property));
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
    public void openBecomeLandlord() {
        pushFragment(BecomeLandlordFragment.newInstance());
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
    public void openApplicationReview(@NonNull BookingDto booking) {
        pushFragment(ApplicationReviewFragment.newInstance(booking));
    }

    @Override
    public void navigateBack() {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack();
        } else {
            SessionManager sessionManager = ((ToLetApplication) getApplication()).getSessionManager();
            if (sessionManager.hasToken()) {
                navigateToMainShell();
            } else {
                navigateToWelcome();
            }
        }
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

    private void replaceRoot(@NonNull Fragment fragment, @Nullable String tag) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, fragment, tag)
                .commit();
    }

    private void pushFragment(@NonNull Fragment fragment) {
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

    private void configureSystemBarsAppearance() {
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isLightMode = nightModeFlags != Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(isLightMode);
        insetsController.setAppearanceLightNavigationBars(isLightMode);
    }
}
