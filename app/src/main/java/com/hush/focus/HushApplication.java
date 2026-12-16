package com.hush.focus;

import android.app.Application;

import com.hush.focus.app.AppContainer;
import com.hush.focus.session.HushNotifications;

/**
 * Application entry point that initializes app services.
 */
public class HushApplication extends Application {

    private AppContainer container;



    /**
     * Initializes the component and its views.
     */
    @Override
    public void onCreate() {
        super.onCreate();
        container = AppContainer.get(this);
        HushNotifications.createChannels(this);
        container.initialize();
    }

    public AppContainer getContainer() {
        return container;
    }
}
