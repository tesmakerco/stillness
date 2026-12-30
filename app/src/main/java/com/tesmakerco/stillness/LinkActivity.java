package com.tesmakerco.stillness;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Takes links from other apps. It has no screen, so pausing or stopping never brings Stillness to the front. */
public final class LinkActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String words = getIntent().getDataString();
        Link link = Link.read(words);
        if (link != null && link.verb.equals("timer")) {
            startActivity(new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW).setData(getIntent().getData())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } else if (link != null) {
            MainActivity.obey(link);
        }
        finish();
    }
}
