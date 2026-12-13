package local.scantimer;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

public final class ConfigureRideActivity extends Activity {
    static final String PREFERENCES = "ride_shortcut";
    static final String[] TEXT_FIELDS = {"id", "ext_info", "digest", "token"};

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent intent = getIntent();
        SharedPreferences.Editor editor = getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit();
        for (String field : TEXT_FIELDS) {
            String value = intent.getStringExtra(field);
            if (value == null || value.isEmpty()) {
                finish();
                return;
            }
            editor.putString(field, value);
        }
        editor.putInt("type", intent.getIntExtra("type", 1))
                .putInt("ext_info_1", intent.getIntExtra("ext_info_1", 0))
                .apply();
        finish();
    }
}
