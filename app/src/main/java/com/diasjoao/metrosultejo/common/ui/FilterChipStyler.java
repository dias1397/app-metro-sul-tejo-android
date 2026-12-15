package com.diasjoao.metrosultejo.common.ui;

import android.content.Context;
import android.content.res.ColorStateList;

import com.diasjoao.metrosultejo.R;
import com.google.android.material.button.MaterialButton;

public final class FilterChipStyler {

    private FilterChipStyler() {}

    public static void apply(
            Context context,
            MaterialButton button,
            boolean selected,
            int selectedColor,
            int unselectedIconColor) {
        int backgroundColor = context.getColor(
                selected ? selectedColor : R.color.colorSurface);
        int foregroundColor = context.getColor(
                selected ? R.color.colorOnPrimary : R.color.colorOnSurface);

        button.setBackgroundTintList(ColorStateList.valueOf(backgroundColor));
        button.setTextColor(foregroundColor);
        button.setStrokeColor(ColorStateList.valueOf(context.getColor(R.color.line_chip_border)));
        if (button.getIcon() != null) {
            button.setIconTint(ColorStateList.valueOf(context.getColor(
                    selected ? R.color.colorOnPrimary : unselectedIconColor)));
        }
    }
}
