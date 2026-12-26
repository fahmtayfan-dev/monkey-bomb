package com.zeyad.monkeybomb;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.android.gms.nearby.Nearby;
import com.google.android.gms.nearby.connection.AdvertisingOptions;
import com.google.android.gms.nearby.connection.ConnectionInfo;
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback;
import com.google.android.gms.nearby.connection.ConnectionResolution;
import com.google.android.gms.nearby.connection.ConnectionsClient;
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo;
import com.google.android.gms.nearby.connection.DiscoveryOptions;
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback;
import com.google.android.gms.nearby.connection.Payload;
import com.google.android.gms.nearby.connection.PayloadCallback;
import com.google.android.gms.nearby.connection.PayloadTransferUpdate;
import com.google.android.gms.nearby.connection.Strategy;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Thin wrapper over Google Nearby Connections, P2P_STAR only:
 * the host advertises, everybody else discovers and asks to connect.
 * Works fully offline (Bluetooth + Wi-Fi direct under the hood).
 */
public class NearbyConnectionManager {

    private static final String TAG = "NearbyConn";

    public interface Listener {
        default void onEndpointFound(String endpointId, String endpointName) {
        }

        default void onEndpointLost(String endpointId) {
        }

        default void onConnected(String endpointId, String endpointName) {
        }

        default void onDisconnected(String endpointId) {
        }

        default void onMessage(String endpointId, String json) {
        }

        default void onError(String message) {
        }
    }

    private final ConnectionsClient client;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> connected = new LinkedHashSet<>();
    private Listener listener;
    private String localName = "لاعب";
    private boolean advertising;
    private boolean discovering;

    public NearbyConnectionManager(Context context) {
        this.client = Nearby.getConnectionsClient(context.getApplicationContext());
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setLocalName(String name) {
        if (name != null && !name.trim().isEmpty()) {
            this.localName = name.trim();
        }
    }

    public boolean isAdvertising() {
        return advertising;
    }

    public boolean isDiscovering() {
        return discovering;
    }

    public List<String> connectedEndpoints() {
        return new ArrayList<>(connected);
    }

    public int connectedCount() {
        return connected.size();
    }

    private final ConnectionLifecycleCallback lifecycle = new ConnectionLifecycleCallback() {
        @Override
        public void onConnectionInitiated(String endpointId, ConnectionInfo info) {
            // Both sides accept: the host accepts the joiner, and P2P_STAR needs no pairing UI.
            client.acceptConnection(endpointId, payloadCallback)
                    .addOnFailureListener(e -> post(() -> fail("قبول الاتصال فشل: " + e.getMessage())));
        }

        @Override
        public void onConnectionResult(String endpointId, ConnectionResolution resolution) {
            if (resolution.getStatus().isSuccess()) {
                connected.add(endpointId);
                String name = endpointId;
                post(() -> {
                    if (listener != null) {
                        listener.onConnected(endpointId, name);
                    }
                });
            } else {
                post(() -> fail("الاتصال اترفض: " + resolution.getStatus().getStatusMessage()));
            }
        }

        @Override
        public void onDisconnected(String endpointId) {
            connected.remove(endpointId);
            post(() -> {
                if (listener != null) {
                    listener.onDisconnected(endpointId);
                }
            });
        }
    };

    private final PayloadCallback payloadCallback = new PayloadCallback() {
        @Override
        public void onPayloadReceived(String endpointId, Payload payload) {
            if (payload.getType() != Payload.Type.BYTES || payload.asBytes() == null) {
                return;
            }
            final String json = new String(payload.asBytes(), StandardCharsets.UTF_8);
            post(() -> {
                if (listener != null) {
                    listener.onMessage(endpointId, json);
                }
            });
        }

        @Override
        public void onPayloadTransferUpdate(String endpointId, PayloadTransferUpdate update) {
            // Byte payloads arrive whole in onPayloadReceived; nothing to track here.
        }
    };

    private final EndpointDiscoveryCallback discoveryCallback = new EndpointDiscoveryCallback() {
        @Override
        public void onEndpointFound(String endpointId, DiscoveredEndpointInfo info) {
            final String name = info.getEndpointName();
            post(() -> {
                if (listener != null) {
                    listener.onEndpointFound(endpointId, name);
                }
            });
        }

        @Override
        public void onEndpointLost(String endpointId) {
            post(() -> {
                if (listener != null) {
                    listener.onEndpointLost(endpointId);
                }
            });
        }
    };

    /** Host side: announce the room so other phones can find it. */
    public void startAdvertising() {
        AdvertisingOptions options = new AdvertisingOptions.Builder()
                .setStrategy(Strategy.P2P_STAR)
                .build();
        advertising = true;
        client.startAdvertising(localName, Protocol.SERVICE_ID, lifecycle, options)
                .addOnFailureListener(e -> post(() -> {
                    advertising = false;
                    fail("الإعلان عن الروم فشل: " + e.getMessage());
                }));
    }

    /** Joiner side: look for rooms nearby. */
    public void startDiscovery() {
        DiscoveryOptions options = new DiscoveryOptions.Builder()
                .setStrategy(Strategy.P2P_STAR)
                .build();
        discovering = true;
        client.startDiscovery(Protocol.SERVICE_ID, discoveryCallback, options)
                .addOnFailureListener(e -> post(() -> {
                    discovering = false;
                    fail("البحث عن روم فشل: " + e.getMessage());
                }));
    }

    /** Joiner side: ask the host of a found room to connect. */
    public void connect(String endpointId) {
        client.requestConnection(localName, endpointId, lifecycle)
                .addOnFailureListener(e -> post(() -> fail("طلب الاتصال فشل: " + e.getMessage())));
    }

    public void send(String endpointId, String json) {
        client.sendPayload(endpointId, Payload.fromBytes(json.getBytes(StandardCharsets.UTF_8)))
                .addOnFailureListener(e -> Log.w(TAG, "send failed: " + e.getMessage()));
    }

    public void broadcast(String json) {
        if (connected.isEmpty()) {
            return;
        }
        client.sendPayload(new ArrayList<>(connected),
                Payload.fromBytes(json.getBytes(StandardCharsets.UTF_8)))
                .addOnFailureListener(e -> Log.w(TAG, "broadcast failed: " + e.getMessage()));
    }

    public void stopAdvertising() {
        advertising = false;
        client.stopAdvertising();
    }

    public void stopDiscovery() {
        discovering = false;
        client.stopDiscovery();
    }

    /** Stops everything and drops every peer. */
    public void shutdown() {
        stopAdvertising();
        stopDiscovery();
        try {
            client.stopAllEndpoints();
        } catch (Exception e) {
            Log.w(TAG, "shutdown: " + e.getMessage());
        }
        connected.clear();
    }

    private void post(Runnable r) {
        main.post(r);
    }

    private void fail(String message) {
        Log.w(TAG, message);
        if (listener != null) {
            listener.onError(message);
        }
    }
}
