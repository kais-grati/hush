package com.hush.focus.data.repo.javaport;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import androidx.annotation.NonNull;

import io.reactivex.rxjava3.core.BackpressureStrategy;
import io.reactivex.rxjava3.core.Flowable;

/**
 * Java port of the Kotlin NetworkMonitor. The Kotlin callbackFlow used
 * {@code conflate}, so the Rx equivalent is a LATEST-backpressure stream with
 * distinct values.
 */
public final class NetworkMonitor {

    private final ConnectivityManager manager;

    public NetworkMonitor(Context context) {
        this.manager = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    public Flowable<Boolean> isOnline() {
        return Flowable.<Boolean>create(emitter -> {
            ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
                private void send(boolean online) {
                    if (!emitter.isCancelled()) {
                        emitter.onNext(online);
                    }
                }

                @Override
                public void onAvailable(@NonNull Network network) {
                    send(true);
                }

                @Override
                public void onLost(@NonNull Network network) {
                    send(isCurrentlyOnline());
                }

                @Override
                public void onCapabilitiesChanged(
                        @NonNull Network network,
                        @NonNull NetworkCapabilities networkCapabilities
                ) {
                    send(networkCapabilities.hasCapability(
                            NetworkCapabilities.NET_CAPABILITY_VALIDATED));
                }
            };
            NetworkRequest request = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();
            if (!emitter.isCancelled()) {
                emitter.onNext(isCurrentlyOnline());
            }
            if (manager != null) {
                try {
                    manager.registerNetworkCallback(request, callback);
                } catch (RuntimeException ignored) {
                    // Kotlin wrapped registration in runCatching.
                }
            }
            emitter.setCancellable(() -> {
                if (manager != null) {
                    try {
                        manager.unregisterNetworkCallback(callback);
                    } catch (RuntimeException ignored) {
                        // Kotlin wrapped unregistration in runCatching.
                    }
                }
            });
        }, BackpressureStrategy.LATEST).distinctUntilChanged();
    }

    public boolean isCurrentlyOnline() {
        ConnectivityManager cm = manager;
        if (cm == null) {
            return false;
        }
        Network network = cm.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
}
