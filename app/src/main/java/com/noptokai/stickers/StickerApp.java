package com.noptokai.stickers;

import android.app.Application;

import com.facebook.drawee.backends.pipeline.Fresco;
import com.noptokai.stickers.config.AppContainer;


public class StickerApp extends Application {


    private AppContainer appContainer;


    @Override
    public void onCreate() {
        super.onCreate();
        Fresco.initialize(this);
        appContainer = new AppContainer(getApplicationContext());
    }

    public AppContainer appContainer() {
        return appContainer;
    }

}
