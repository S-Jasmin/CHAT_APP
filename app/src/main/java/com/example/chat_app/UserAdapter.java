package com.example.chat_app;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.MyViewHolder> {

    private Context context;

    private List<UserModel> userModelList;
    private List<UserModel> userModelListFull;

    public UserAdapter(Context context) {
        this.context = context;
        userModelList = new ArrayList<>();
        userModelListFull = new ArrayList<>();
    }

    public void add(UserModel userModel) {
        userModelList.add(userModel);
        userModelListFull.add(userModel);
        notifyDataSetChanged();
    }

    public void clear() {
        userModelList.clear();
        userModelListFull.clear();
        notifyDataSetChanged();
    }

    public void filter(String text) {
        userModelList.clear();
        if (text.isEmpty()) {
            userModelList.addAll(userModelListFull);
        } else {
            text = text.toLowerCase();
            for (UserModel item : userModelListFull) {
                if (item.getUserName().toLowerCase().contains(text) ||
                        item.getUserEmail().toLowerCase().contains(text)) {
                    userModelList.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }


    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.user_row, parent, false);
        return new MyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        UserModel userModel = userModelList.get(position);

        holder.name.setText(userModel.getUserName());
        if (userModel.isOnline()) {
            holder.presence.setText("Online");
        } else if (userModel.getLastSeen() > 0) {
            SimpleDateFormat seenSdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
            holder.presence.setText("Last seen " + seenSdf.format(new Date(userModel.getLastSeen())));
        } else {
            holder.presence.setText("Offline");
        }

        if (userModel.getProfilePhoto() != null && !userModel.getProfilePhoto().isEmpty()) {
            Glide.with(context)
                    .load(userModel.getProfilePhoto())
                    .placeholder(R.drawable.person_image)
                    .into(holder.profileImage);
        } else {
            holder.profileImage.setImageResource(R.drawable.person_image);
        }

        // Fetch last message
        String senderId = FirebaseAuth.getInstance().getUid();
        String receiverId = userModel.getUserId();
        String senderRoom = senderId + receiverId;

        FirebaseDatabase.getInstance().getReference("chats")
                .child(senderRoom)
                .orderByChild("timestamp")
                .limitToLast(1)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.hasChildren()) {
                            for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                                MessageModel messageModel = dataSnapshot.getValue(MessageModel.class);
                                if (messageModel != null) {
                                    holder.lastMsg.setText(messageModel.getMessage());

                                    SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
                                    String timeStr = sdf.format(new Date(messageModel.getTimestamp()));
                                    holder.lastTime.setText(timeStr);
                                }
                            }
                        } else {
                            holder.lastMsg.setText("No messages yet");
                            holder.lastTime.setText("");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(context, ChatActivity.class);
                intent.putExtra("id", userModel.getUserId());
                intent.putExtra("name", userModel.getUserName());
                intent.putExtra("photo", userModel.getProfilePhoto());
                context.startActivity(intent);
            }
        });
    }

    @Override
    public int getItemCount() {
        return userModelList.size();
    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {
        private TextView name, lastMsg, lastTime, presence;
        ImageView profileImage;

        public MyViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.userName);
            presence = itemView.findViewById(R.id.userPresence);
            lastMsg = itemView.findViewById(R.id.lastMessage);
            lastTime = itemView.findViewById(R.id.lastMessageTime);
            profileImage = itemView.findViewById(R.id.profileImage);
        }
    }
}

