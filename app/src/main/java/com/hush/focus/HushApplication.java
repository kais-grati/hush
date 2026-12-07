package com.hush.focus;

import android.app.Application;

import com.hush.focus.app.javaport.JavaAppContainer;
import com.hush.focus.session.javaport.HushNotifications;

/** Java application root for the final Hush build. */
public class HushApplication extends Application {

    private JavaAppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = JavaAppContainer.get(this);
        HushNotifications.createChannels(this);
        container.initialize();
    }

    public JavaAppContainer getContainer() {
        return container;
    }
}
