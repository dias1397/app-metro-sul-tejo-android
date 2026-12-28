package com.diasjoao.metrosultejo.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.diasjoao.metrosultejo.R;

public final class BetaVersionUtils {

    private BetaVersionUtils() {
    }

    public static void openBetaProgram(Context context) {
        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(context.getString(R.string.beta_opt_in_url))
        );

        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.beta_link_error, Toast.LENGTH_SHORT).show();
        }
    }
}
