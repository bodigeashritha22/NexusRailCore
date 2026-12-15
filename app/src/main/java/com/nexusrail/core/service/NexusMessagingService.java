package com.nexusrail.core.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.nexusrail.core.R;
import com.nexusrail.core.ui.MainActivity;
import java.util.HashMap;
import java.util.Map;

public class NexusMessagingService extends FirebaseMessagingService {

    private static final String CHANNEL_BOOKING   = "nexus_booking";
    private static final String CHANNEL_LOSTFOUND = "nexus_lostfound";
    private static final String CHANNEL_GENERAL   = "nexus_general";

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        String title  = "NexusRail Core";
        String body   = "";
        String type   = "general";
        String itemId = "";

        // Notification payload
        if (remoteMessage.getNotification() != null) {
            title = remoteMessage.getNotification().getTitle() != null
                    ? remoteMessage.getNotification().getTitle() : title;
            body  = remoteMessage.getNotification().getBody() != null
                    ? remoteMessage.getNotification().getBody() : body;
        }

        // Data payload (priority — overrides notification payload)
        Map<String, String> data = remoteMessage.getData();
        if (!data.isEmpty()) {
            if (data.containsKey("title")) title  = data.get("title");
            if (data.containsKey("body"))  body   = data.get("body");
            if (data.containsKey("type"))  type   = data.get("type");
            if (data.containsKey("itemId")) itemId = data.get("itemId");
        }

        showNotification(title, body, type, itemId);
    }

    private void showNotification(String title, String body,
                                  String type, String itemId) {
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        createChannels(manager);

        String channelId = getChannelId(type);

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("notificationType", type);
        intent.putExtra("itemId",           itemId);

        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                ? PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT
                : PendingIntent.FLAG_ONE_SHOT;
        PendingIntent pendingIntent =
                PendingIntent.getActivity(this, (int) System.currentTimeMillis(),
                        intent, flags);

        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, channelId)
                        .setSmallIcon(R.drawable.ic_train_notification)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                        .setAutoCancel(true)
                        .setSound(defaultSoundUri)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setContentIntent(pendingIntent);

        // Different icons per type
        switch (type) {
            case "booking":
                builder.setColor(getColor(R.color.primary_blue));
                break;
            case "lostfound":
                builder.setColor(getColor(R.color.accent_orange));
                break;
            case "match":
                builder.setColor(getColor(R.color.success_green));
                break;
        }

        manager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private String getChannelId(String type) {
        switch (type) {
            case "booking": return CHANNEL_BOOKING;
            case "lostfound":
            case "match":   return CHANNEL_LOSTFOUND;
            default:        return CHANNEL_GENERAL;
        }
    }

    private void createChannels(NotificationManager manager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel bookingCh = new NotificationChannel(
                    CHANNEL_BOOKING, "Booking Alerts",
                    NotificationManager.IMPORTANCE_HIGH);
            bookingCh.setDescription("Ticket booking confirmations and updates");

            NotificationChannel lostFoundCh = new NotificationChannel(
                    CHANNEL_LOSTFOUND, "Lost & Found Alerts",
                    NotificationManager.IMPORTANCE_HIGH);
            lostFoundCh.setDescription("Lost item matches and status updates");

            NotificationChannel generalCh = new NotificationChannel(
                    CHANNEL_GENERAL, "General",
                    NotificationManager.IMPORTANCE_DEFAULT);
            generalCh.setDescription("General NexusRail notifications");

            manager.createNotificationChannel(bookingCh);
            manager.createNotificationChannel(lostFoundCh);
            manager.createNotificationChannel(generalCh);
        }
    }

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        // Save new FCM token to Firestore and backend
        com.google.firebase.auth.FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("fcmToken", token);
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(user.getUid())
                    .update(data);

            // Also update backend
            Map<String, String> body = new HashMap<>();
            body.put("fcmToken", token);
            com.nexusrail.core.network.ApiClient.getService()
                    .updateFcmToken(body)
                    .enqueue(new retrofit2.Callback<com.nexusrail.core.model.ApiResponse<String>>() {
                @Override
                public void onResponse(
                        retrofit2.Call<com.nexusrail.core.model.ApiResponse<String>> call,
                        retrofit2.Response<com.nexusrail.core.model.ApiResponse<String>> r) {}
                @Override
                public void onFailure(
                        retrofit2.Call<com.nexusrail.core.model.ApiResponse<String>> c,
                        Throwable t) {}
            });
        }
    }
}
