package com.example.cashflow;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import io.realm.Realm;
import io.realm.RealmConfiguration;

public class CashFlowApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        
        // Force light mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        
        // Initialize Realm
        Realm.init(this);
        
        // Configure Realm
        RealmConfiguration config = new RealmConfiguration.Builder()
                .name("cashflow.realm")
                .schemaVersion(2)
                .deleteRealmIfMigrationNeeded()
                .allowWritesOnUiThread(true)
                .allowQueriesOnUiThread(true)
                .build();
                
        Realm.setDefaultConfiguration(config);
    }
}
