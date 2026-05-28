package com.clubeditor.books;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int PURPLE = Color.rgb(36, 0, 184);
    static final int BLUE = Color.rgb(0, 185, 234);
    static final int TEXT = Color.rgb(17, 17, 17);

    private Ui() {}

    static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }

    static TextView text(Activity activity, String value, int sp, int style) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(TEXT);
        view.setTypeface(Typeface.DEFAULT, style);
        view.setLineSpacing(dp(activity, 2), 1);
        return view;
    }

    static Button button(Activity activity, String label, int background, int textColor) {
        Button button = new Button(activity);
        button.setText(label);
        button.setTextColor(textColor);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setBackgroundResource(background);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(activity, 48));
        return button;
    }

    static LinearLayout vertical(Activity activity) {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    static LinearLayout horizontal(Activity activity) {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    static void margin(Activity activity, View view, int l, int t, int r, int b) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                view.getLayoutParams() == null ? LinearLayout.LayoutParams.MATCH_PARENT : view.getLayoutParams().width,
                view.getLayoutParams() == null ? LinearLayout.LayoutParams.WRAP_CONTENT : view.getLayoutParams().height
        );
        params.setMargins(dp(activity, l), dp(activity, t), dp(activity, r), dp(activity, b));
        view.setLayoutParams(params);
    }
}
