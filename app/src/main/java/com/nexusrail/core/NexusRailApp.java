package com.nexusrail.core;

import android.app.Application;
import com.google.firebase.FirebaseApp;

public class NexusRailApp extends Application {

    private static NexusRailApp instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        FirebaseApp.initializeApp(this);
    }

    public static NexusRailApp getInstance() {
        return instance;
    }
}