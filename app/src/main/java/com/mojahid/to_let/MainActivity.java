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
import com.mojahid.to_let.ui.AuthNavigator;
import com.mojahid.to_let.ui.auth.ForgotPasswordFragment;
import com.mojahid.to_let.ui.auth.LoginFragment;
import com.mojahid.to_let.ui.auth.RegisterFragment;
import com.mojahid.to_let.ui.auth.VerifyOtpFragment;
import com.mojahid.to_let.ui.auth.WelcomeFragment;
import com.mojahid.to_let.ui.home.ProfileFragment;

public class MainActivity extends AppCompatActivity implements AuthNavigator {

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

        if (savedInstanceState == null) {
            SessionManager sessionManager = ((ToLetApplication) getApplication()).getSessionManager();
            if (sessionManager.hasToken()) {
                navigateToProfile();
            } else {
                navigateToWelcome();
            }
        }
    }

    @Override
    public void navigateToWelcome() {
        clearBackStack();
        replaceRoot(WelcomeFragment.newInstance());
    }

    @Override
    public void navigateToLogin(@Nullable String infoMessage) {
        // Ensure Welcome sits at root when returning from logout/reset, or push from Welcome
        if (infoMessage != null && !infoMessage.isEmpty()) {
            clearBackStack();
            replaceRoot(WelcomeFragment.newInstance());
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
        clearBackStack();
        replaceRoot(ProfileFragment.newInstance());
    }

    @Override
    public void navigateBack() {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack();
        } else {
            navigateToWelcome();
        }
    }

    private void replaceRoot(@NonNull Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, fragment)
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
