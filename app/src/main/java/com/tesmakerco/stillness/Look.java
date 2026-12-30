package com.tesmakerco.stillness;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The lettering, buttons and picture cards. */
final class Look {
    interface Pick { void at(int index); }

    static final int WHITE = 0xFFFFFFFF;
    static final int SOFT = 0xB8FFFFFF;
    private static final int INK = 0xFF11151C;

    private final Context context;
    private final Typeface sans;

    Look(Context context) {
        this.context = context;
        sans = context.getResources().getFont(R.font.sans);
    }

    int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    TextView text(String words, float size, int weight, int color) {
        TextView view = new TextView(context);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(sans);
        view.setFontVariationSettings("'wght' " + weight + ", 'opsz' " + (size >= 28 ? 32 : 14));
        view.setIncludeFontPadding(false);
        return view;
    }

    TextView button(String words, float size, float wide, float high) {
        TextView view = text(words, size, 500, WHITE);
        view.setPadding(dp(wide), dp(high), dp(wide), dp(high));
        view.setGravity(Gravity.CENTER);
        view.setFocusable(true);
        view.setClickable(true);
        StateListDrawable back = new StateListDrawable();
        back.addState(new int[]{android.R.attr.state_focused}, pill(WHITE, 0));
        back.addState(new int[]{android.R.attr.state_selected}, pill(0x33FFFFFF, 0x99FFFFFF));
        back.addState(new int[]{}, pill(0x1AFFFFFF, 0));
        view.setBackground(back);
        view.setTextColor(new ColorStateList(new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_selected}, {}},
                new int[]{INK, WHITE, 0xD9FFFFFF}));
        grow(view, view, 1.05f);
        return view;
    }

    /** One line of buttons that slides sideways to follow the focus. */
    View[] buttons(LinearLayout box, String heading, String[] names, Pick pick) {
        View[] all = new View[names.length];
        for (int i = 0; i < names.length; i++) all[i] = button(names[i], 15, 16, 10);
        line(box, heading, all, 8, pick);
        return all;
    }

    /** One line of pictures with their names underneath. */
    View[] cards(LinearLayout box, String heading, String[] names, int[] pictures, Pick pick) {
        View[] all = new View[names.length];
        for (int i = 0; i < names.length; i++) {
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setFocusable(true);
            card.setClickable(true);
            ImageView picture = new ImageView(context);
            picture.setImageResource(pictures[i]);
            picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
            picture.setClipToOutline(true);
            picture.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(10));
                }
            });
            FrameLayout frame = new FrameLayout(context);
            frame.setDuplicateParentStateEnabled(true);
            StateListDrawable ring = new StateListDrawable();
            ring.addState(new int[]{android.R.attr.state_focused}, ring(WHITE, 3));
            ring.addState(new int[]{android.R.attr.state_selected}, ring(0xB3FFFFFF, 1.5f));
            ring.addState(new int[]{}, ring(0, 0));
            frame.setForeground(ring);
            frame.addView(picture, new FrameLayout.LayoutParams(dp(126), dp(71), Gravity.CENTER));
            card.addView(frame, new LinearLayout.LayoutParams(dp(136), dp(81)));
            TextView name = text(names[i], 13, 500, SOFT);
            name.setGravity(Gravity.CENTER);
            name.setDuplicateParentStateEnabled(true);
            name.setTextColor(new ColorStateList(new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_selected}, {}},
                    new int[]{WHITE, WHITE, 0xA6FFFFFF}));
            card.addView(name, new LinearLayout.LayoutParams(-1, dp(20)));
            grow(card, frame, 1.06f);
            all[i] = card;
        }
        line(box, heading, all, 2, pick);
        return all;
    }

    private void line(LinearLayout box, String heading, View[] all, float gap, Pick pick) {
        TextView head = text(heading, 13, 500, SOFT);
        head.setPadding(dp(56), dp(16), 0, dp(4));
        box.addView(head);
        HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(56 - gap / 2 - (gap == 2 ? 4 : 0)), 0, dp(56), 0);
        LinearLayout row = new LinearLayout(context);
        row.setClipChildren(false);
        row.setPadding(0, dp(4), 0, dp(4));
        for (int i = 0; i < all.length; i++) {
            int index = i;
            all[i].setOnClickListener(v -> pick.at(index));
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-2, -2);
            at.setMargins(dp(gap / 2), 0, dp(gap / 2), 0);
            row.addView(all[i], at);
        }
        scroll.addView(row);
        scroll.setClipChildren(false);
        box.addView(scroll, new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static void grow(View focused, View grows, float size) {
        focused.setOnFocusChangeListener((v, has) ->
                grows.animate().scaleX(has ? size : 1f).scaleY(has ? size : 1f).setDuration(160).start());
    }

    private GradientDrawable pill(int fill, int line) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(30));
        if (line != 0) shape.setStroke(dp(1), line);
        return shape;
    }

    private GradientDrawable ring(int color, float width) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(14));
        if (color != 0) shape.setStroke(dp(width), color);
        return shape;
    }

    static void mark(View[] all, int chosen) {
        for (int i = 0; i < all.length; i++) all[i].setSelected(i == chosen);
    }

    static void fade(View view, float alpha, long ms) {
        view.animate().cancel();
        view.animate().alpha(alpha).setDuration(ms).start();
    }
}
