package com.example.chat_app;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class FcmSender {

    // Replace with your Firebase Cloud Messaging server key.
    // For production apps, send notifications from secure backend/cloud functions.
    private static final String FCM_SERVER_KEY = "REPLACE_WITH_FCM_SERVER_KEY";
    private static final String FCM_URL = "https://fcm.googleapis.com/fcm/send";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    public static void sendMessageNotification(
            String receiverToken,
            String senderId,
            String senderName,
            String senderPhoto,
            String messageText
    ) {
        if (receiverToken == null || receiverToken.isEmpty()) {
            return;
        }
        if (FCM_SERVER_KEY.startsWith("REPLACE_WITH")) {
            return;
        }

        try {
            JSONObject data = new JSONObject();
            data.put("title", senderName);
            data.put("body", messageText);
            data.put("senderId", senderId);
            data.put("senderName", senderName);
            data.put("senderPhoto", senderPhoto == null ? "" : senderPhoto);

            JSONObject payload = new JSONObject();
            payload.put("to", receiverToken);
            payload.put("priority", "high");
            payload.put("data", data);

            RequestBody body = RequestBody.create(payload.toString(), JSON);
            Request request = new Request.Builder()
                    .url(FCM_URL)
                    .post(body)
                    .addHeader("Authorization", "key=" + FCM_SERVER_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build();

            new Thread(() -> {
                OkHttpClient client = new OkHttpClient();
                try (Response ignored = client.newCall(request).execute()) {
                    // Intentionally ignored for fire-and-forget behavior.
                } catch (IOException ignored) {
                    // Ignore temporary network issues for notification sending.
                }
            }).start();
        } catch (Exception ignored) {
            // Ignore JSON building errors.
        }
    }
}
