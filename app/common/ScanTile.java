package local.scantimer;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public final class ScanTile extends TileService {
    @Override public void onStartListening() {
        ReturnNotification.restoreIfMissing(this);
        Tile tile = getQsTile();
        boolean ridePending = ReturnNotification.isPending(this);
        tile.setLabel((ridePending ? "还车" : "骑车")+RideRoute.SUFFIX);
        tile.setState(ridePending ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override public void onClick() {
        if (isLocked()) {
            unlockAndRun(this::launch);
        } else {
            launch();
        }
    }

    private void launch() {
        Intent intent = new Intent(this, ScanActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        } else {
            startActivityAndCollapse(intent);
        }
    }
}
