package com.diasjoao.metrosultejo.common.ui;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

/**
 * Applies edge-to-edge window insets consistently across activities so the toolbar
 * stays full-bleed behind the status bar/cutout while content and ads below it
 * avoid both system bars and display cutouts in portrait and landscape.
 */
public final class WindowInsetsHelper {

    private WindowInsetsHelper() {
    }

    public static void applyEdgeToEdge(
            @NonNull AppCompatActivity activity,
            @NonNull ViewGroup root,
            @NonNull View toolbar
    ) {
        final int toolbarBaseHeight = toolbar.getLayoutParams().height;
        final int childCount = root.getChildCount();

        final View[] contentViews = new View[childCount];
        final boolean[] useMargin = new boolean[childCount];
        final int[] initialLeft = new int[childCount];
        final int[] initialTop = new int[childCount];
        final int[] initialRight = new int[childCount];
        final int[] initialBottom = new int[childCount];

        for (int i = 0; i < childCount; i++) {
            View child = root.getChildAt(i);
            if (child == toolbar) {
                continue;
            }
            contentViews[i] = child;
            boolean isMarginView = (child instanceof CardView || child instanceof MaterialButton)
                    && child.getLayoutParams() instanceof ViewGroup.MarginLayoutParams;
            useMargin[i] = isMarginView;
            if (isMarginView) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) child.getLayoutParams();
                initialLeft[i] = mlp.leftMargin;
                initialTop[i] = mlp.topMargin;
                initialRight[i] = mlp.rightMargin;
                initialBottom[i] = mlp.bottomMargin;
            } else {
                initialLeft[i] = child.getPaddingLeft();
                initialTop[i] = child.getPaddingTop();
                initialRight[i] = child.getPaddingRight();
                initialBottom[i] = child.getPaddingBottom();
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );

            ViewGroup.LayoutParams lp = toolbar.getLayoutParams();
            lp.height = toolbarBaseHeight + bars.top;
            toolbar.setLayoutParams(lp);
            toolbar.setPadding(bars.left, bars.top, bars.right, 0);

            for (int i = 0; i < contentViews.length; i++) {
                View child = contentViews[i];
                if (child == null) {
                    continue;
                }
                if (useMargin[i]) {
                    ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) child.getLayoutParams();
                    mlp.leftMargin = initialLeft[i] + bars.left;
                    mlp.rightMargin = initialRight[i] + bars.right;
                    child.setLayoutParams(mlp);
                } else {
                    child.setPadding(
                            initialLeft[i] + bars.left,
                            initialTop[i],
                            initialRight[i] + bars.right,
                            initialBottom[i]
                    );
                }
            }

            v.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });

        WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
    }
}
