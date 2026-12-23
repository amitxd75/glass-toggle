package com.amitxd.glasstoggle.service;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import com.amitxd.glasstoggle.adb.GlassRunner;

public final class GlassTileService extends TileService {
    @Override
    public void onStartListening() {
        syncTile();
    }

    @Override
    public void onClick() {
        final boolean target = !GlassRunner.isEnabled(this);
        Tile t = getQsTile();
        if (t != null) {
            t.setState(Tile.STATE_UNAVAILABLE);
            t.setLabel("Working...");
            t.updateTile();
        }
        GlassRunner.applyAsync(this, target, true, (ok, msg) -> {
            Tile tile = getQsTile();
            if (tile != null) {
                tile.setState(GlassRunner.isEnabled(this) ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
                tile.setLabel("Glass UI");
                tile.updateTile();
            }
        });
    }

    private void syncTile() {
        Tile t = getQsTile();
        if (t != null) {
            t.setState(GlassRunner.isEnabled(this) ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            t.setLabel("Glass UI");
            t.updateTile();
        }
    }
}
