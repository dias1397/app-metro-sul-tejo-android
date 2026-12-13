package com.diasjoao.metrosultejo.ui.activity;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.diasjoao.metrosultejo.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textview.MaterialTextView;

public class SettingsV2Activity extends AppCompatActivity {

    private static final String PREFS_NAME = "settings";
    private static final String THEME_KEY = "theme_mode";
    private static final int[] THEME_MODES = {
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES
    };

    private SharedPreferences preferences;
    private MaterialTextView themeValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings_v2);

        setupWindow();
        preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        setupLanguage();
        setupThemeOptions();
        findViewById(R.id.about_row).setOnClickListener(v -> openAbout());
        setupOpinionActions();

        MaterialTextView footer = findViewById(R.id.settings_footer);
        footer.setText(getString(R.string.settings_v2_footer, getString(R.string.app_name),
                getString(R.string.appVersionNumber)));
    }

    private void setupWindow() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        int toolbarBaseHeight = toolbar.getLayoutParams().height;

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.LayoutParams layoutParams = toolbar.getLayoutParams();
            layoutParams.height = toolbarBaseHeight + bars.top;
            toolbar.setLayoutParams(layoutParams);
            toolbar.setPadding(bars.left, bars.top, bars.right, 0);
            view.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });

        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupLanguage() {
        findViewById(R.id.language_row).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.idiom)
                        .setSingleChoiceItems(new String[]{getString(R.string.portuguese)}, 0,
                                (dialog, which) -> { })
                        .setPositiveButton(R.string.settings_v2_confirm, null)
                        .setNegativeButton(R.string.settings_v2_cancel, null)
                        .show());
    }

    private void setupThemeOptions() {
        themeValue = findViewById(R.id.theme_value);
        renderThemeValue(preferences.getInt(THEME_KEY,
                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
        findViewById(R.id.theme_row).setOnClickListener(v -> showThemeDialog());
    }

    private void showThemeDialog() {
        int savedMode = preferences.getInt(THEME_KEY,
                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        int selectedIndex = indexOfTheme(savedMode);
        int[] selected = {selectedIndex};
        String[] themes = {
                getString(R.string.settings_v2_theme_system),
                getString(R.string.settings_v2_theme_light),
                getString(R.string.settings_v2_theme_dark)
        };

        new AlertDialog.Builder(this)
                .setTitle(R.string.theme)
                .setSingleChoiceItems(themes, selectedIndex,
                        (dialog, which) -> selected[0] = which)
                .setPositiveButton(R.string.settings_v2_confirm, (dialog, which) ->
                        selectTheme(THEME_MODES[selected[0]]))
                .setNegativeButton(R.string.settings_v2_cancel, null)
                .show();
    }

    private void selectTheme(int mode) {
        int currentMode = preferences.getInt(THEME_KEY,
                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        if (currentMode == mode) return;

        preferences.edit().putInt(THEME_KEY, mode).apply();
        renderThemeValue(mode);
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    private void renderThemeValue(int mode) {
        int index = indexOfTheme(mode);
        int[] labels = {
                R.string.settings_v2_theme_system,
                R.string.settings_v2_theme_light,
                R.string.settings_v2_theme_dark
        };
        themeValue.setText(labels[index]);
    }

    private int indexOfTheme(int mode) {
        for (int i = 0; i < THEME_MODES.length; i++) {
            if (THEME_MODES[i] == mode) return i;
        }
        return 0;
    }

    private void setupOpinionActions() {
        findViewById(R.id.rate_row).setOnClickListener(v -> openPlayStoreForRating());
        findViewById(R.id.share_row).setOnClickListener(v -> shareApp());
        findViewById(R.id.email_row).setOnClickListener(v -> sendEmail());
    }

    private void openAbout() {
        startActivity(new Intent(this, AboutV2Activity.class));
    }

    private void openPlayStoreForRating() {
        String packageName = getPackageName();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=" + packageName)));
        } catch (ActivityNotFoundException exception) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + packageName)));
        }
    }

    private void shareApp() {
        String packageName = getPackageName();
        String shareMessage = getString(R.string.settings_v2_share_message,
                "https://play.google.com/store/apps/details?id=" + packageName);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
        startActivity(Intent.createChooser(shareIntent, getString(R.string.settings_v2_share_chooser)));
    }

    private void sendEmail() {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:mts.appsuporte@gmail.com"));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.settings_v2_email_subject));

        try {
            startActivity(Intent.createChooser(emailIntent,
                    getString(R.string.settings_v2_email_chooser)));
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.settings_v2_email_error, Toast.LENGTH_SHORT).show();
        }
    }
}
