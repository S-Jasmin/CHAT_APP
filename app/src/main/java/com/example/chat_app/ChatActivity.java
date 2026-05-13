package com.example.chat_app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.example.chat_app.databinding.ActivityChatBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ChatActivity extends AppCompatActivity {
    private static final int REQUEST_POST_NOTIFICATIONS = 2101;

    ActivityChatBinding binding;
    String recieverId;
    DatabaseReference databaseReferenceSender, databaseReferenceReciever;
    String senderRoom, receiverRoom;
    MessageAdapter messageAdapter;
    String currentUserId;
    String receiverName;
    String receiverPhoto;
    String replyingMessageId;
    String replyingText;
    String replyingSenderName;
    DatabaseReference currentUserRef;
    DatabaseReference receiverUserRef;
    DatabaseReference chatsRootRef;
    boolean isTyping;
    TextView userStatus;
    ImageView profileImage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Initialize Toolbar items
        Toolbar toolbar = findViewById(R.id.chatToolbar);
        profileImage = findViewById(R.id.profileImage);
        TextView username = findViewById(R.id.username);
        userStatus = findViewById(R.id.userStatus);
        ImageView logoutIcon = findViewById(R.id.logoutIcon);

        // Set the toolbar as ActionBar
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowTitleEnabled(false);

        // Get receiver name from intent
        receiverName = getIntent().getStringExtra("name");
        if (receiverName != null) {
            username.setText(receiverName);
        }

        receiverPhoto = getIntent().getStringExtra("photo");
        if (receiverPhoto != null && !receiverPhoto.isEmpty()) {
            Glide.with(this)
                    .load(receiverPhoto)
                    .placeholder(R.drawable.person_image)
                    .into(profileImage);
        }


        // Logout click
        logoutIcon.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(ChatActivity.this, AuthenticationActivity.class);
            startActivity(intent);
            finish();
        });

        // Chat setup
        recieverId = getIntent().getStringExtra("id");
        currentUserId = FirebaseAuth.getInstance().getUid();
        if (currentUserId == null || recieverId == null) {
            finish();
            return;
        }
        senderRoom = currentUserId + recieverId;
        receiverRoom = recieverId + currentUserId;
        chatsRootRef = FirebaseDatabase.getInstance().getReference("chats");
        currentUserRef = FirebaseDatabase.getInstance().getReference("users").child(currentUserId);
        receiverUserRef = FirebaseDatabase.getInstance().getReference("users").child(recieverId);

        messageAdapter = new MessageAdapter(this, new MessageAdapter.MessageActionListener() {
            @Override
            public void onUnsend(MessageModel messageModel) {
                unsendMessageForEveryone(messageModel);
            }

            @Override
            public void onEdit(MessageModel messageModel) {
                showEditDialog(messageModel);
            }

            @Override
            public void onReply(MessageModel messageModel) {
                startReply(messageModel);
            }
        });
        binding.recycler.setAdapter(messageAdapter);
        binding.recycler.setLayoutManager(new LinearLayoutManager(this));

        databaseReferenceSender = FirebaseDatabase.getInstance().getReference("chats").child(senderRoom);
        databaseReferenceReciever = FirebaseDatabase.getInstance().getReference("chats").child(receiverRoom);

        databaseReferenceSender
                .orderByChild("timestamp")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        messageAdapter.clear();
                        for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                            MessageModel messageModel = dataSnapshot.getValue(MessageModel.class);
                            if (messageModel != null) {
                                if (!currentUserId.equals(messageModel.getSenderId())
                                        && "sent".equals(messageModel.getStatus())) {
                                    markAsDelivered(messageModel);
                                    markAsReadAndDelivered(messageModel);
                                } else if (!currentUserId.equals(messageModel.getSenderId())
                                        && "delivered".equals(messageModel.getStatus())) {
                                    markAsReadAndDelivered(messageModel);
                                }
                                messageAdapter.add(messageModel);
                            }
                        }
                        if (messageAdapter.getItemCount() > 0) {
                            binding.recycler.scrollToPosition(messageAdapter.getItemCount() - 1);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });

        observeReceiverStatus();
        setupTypingListener();
        setupReplyUi();
        askNotificationPermissionIfNeeded(this);

        binding.sendMessage.setOnClickListener(view -> {
            String message = binding.messageEd.getText().toString();
            if (message.trim().length() > 0) {
                sendMessage(message);
                binding.messageEd.setText("");
                stopTyping();
                clearReply();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        setUserPresence(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        setUserPresence(true);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopTyping();
        setUserPresence(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTyping();
    }

    private void sendMessage(String message) {
        String messageId = UUID.randomUUID().toString();
        long time = System.currentTimeMillis();
        MessageModel messageModel = new MessageModel(messageId, currentUserId, recieverId, message, time);
        if (!TextUtils.isEmpty(replyingMessageId)) {
            messageModel.setReplyToMessageId(replyingMessageId);
            messageModel.setReplyToText(replyingText);
            messageModel.setReplyToSenderName(replyingSenderName);
        }

        messageAdapter.add(messageModel);
        databaseReferenceSender.child(messageId).setValue(messageModel).addOnSuccessListener(unused -> {
            databaseReferenceReciever.child(messageId).setValue(messageModel);
            triggerFcmForReceiver(message);
        }).addOnFailureListener(e -> Toast.makeText(ChatActivity.this, "Failed to send", Toast.LENGTH_SHORT).show());
    }

    private void triggerFcmForReceiver(String message) {
        receiverUserRef.child("fcmToken").get().addOnSuccessListener(snapshot -> {
            String token = snapshot.getValue(String.class);
            FcmSender.sendMessageNotification(token, currentUserId, receiverName, receiverPhoto, message);
        });
    }

    private void observeReceiverStatus() {
        receiverUserRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserModel userModel = snapshot.getValue(UserModel.class);
                if (userModel == null) {
                    userStatus.setText("");
                    return;
                }
                if (currentUserId.equals(userModel.getTypingTo())) {
                    userStatus.setText("typing...");
                    return;
                }
                if (userModel.getProfilePhoto() != null && !userModel.getProfilePhoto().isEmpty()) {
                    Glide.with(ChatActivity.this)
                            .load(userModel.getProfilePhoto())
                            .placeholder(R.drawable.person_image)
                            .into(profileImage);
                }
                if (userModel.isOnline()) {
                    userStatus.setText("Online");
                } else if (userModel.getLastSeen() > 0) {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
                    userStatus.setText("Last seen " + sdf.format(userModel.getLastSeen()));
                } else {
                    userStatus.setText("Offline");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void setupTypingListener() {
        binding.messageEd.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s != null && s.length() > 0) {
                    startTyping();
                } else {
                    stopTyping();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setUserPresence(boolean online) {
        if (currentUserRef == null) {
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("online", online);
        updates.put("lastSeen", System.currentTimeMillis());
        currentUserRef.updateChildren(updates);
    }

    private void startTyping() {
        if (isTyping) {
            return;
        }
        isTyping = true;
        currentUserRef.child("typingTo").setValue(recieverId);
    }

    private void stopTyping() {
        if (!isTyping) {
            return;
        }
        isTyping = false;
        currentUserRef.child("typingTo").setValue("");
    }

    private void markAsDelivered(MessageModel messageModel) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", "delivered");
        updates.put("deliveredAt", System.currentTimeMillis());
        updateMessageInBothRooms(messageModel.getMsgId(), updates);
    }

    private void markAsReadAndDelivered(MessageModel messageModel) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", "read");
        if (messageModel.getDeliveredAt() == 0L) {
            updates.put("deliveredAt", System.currentTimeMillis());
        }
        updates.put("readAt", System.currentTimeMillis());
        updateMessageInBothRooms(messageModel.getMsgId(), updates);
    }

    private void unsendMessageForEveryone(MessageModel messageModel) {
        if (messageModel == null || messageModel.getMsgId() == null) {
            return;
        }
        chatsRootRef.child(senderRoom).child(messageModel.getMsgId()).removeValue();
        chatsRootRef.child(receiverRoom).child(messageModel.getMsgId()).removeValue();
    }

    private void showEditDialog(MessageModel messageModel) {
        final android.widget.EditText editText = new android.widget.EditText(this);
        editText.setText(messageModel.getMessage());
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Edit message")
                .setView(editText)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newMessage = editText.getText().toString().trim();
                    if (newMessage.isEmpty()) {
                        return;
                    }
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("message", newMessage);
                    updates.put("edited", true);
                    updateMessageInBothRooms(messageModel.getMsgId(), updates);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void startReply(MessageModel messageModel) {
        replyingMessageId = messageModel.getMsgId();
        replyingText = messageModel.getMessage();
        replyingSenderName = currentUserId.equals(messageModel.getSenderId()) ? "You" : receiverName;
        binding.replyPreview.setVisibility(View.VISIBLE);
        binding.replyPreviewText.setText(replyingSenderName + ": " + replyingText);
    }

    private void setupReplyUi() {
        binding.cancelReply.setOnClickListener(v -> clearReply());
    }

    private void clearReply() {
        replyingMessageId = null;
        replyingText = null;
        replyingSenderName = null;
        binding.replyPreview.setVisibility(View.GONE);
        binding.replyPreviewText.setText("");
    }

    private void updateMessageInBothRooms(String messageId, Map<String, Object> updates) {
        chatsRootRef.child(senderRoom).child(messageId).updateChildren(updates);
        chatsRootRef.child(receiverRoom).child(messageId).updateChildren(updates);
    }

    private void askNotificationPermissionIfNeeded(Context context) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_POST_NOTIFICATIONS
            );
        }
    }
}
