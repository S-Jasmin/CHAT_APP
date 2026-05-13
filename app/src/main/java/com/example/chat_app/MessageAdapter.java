package com.example.chat_app;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MyViewHolder> {

    public interface MessageActionListener {
        void onUnsend(MessageModel messageModel);
        void onEdit(MessageModel messageModel);
        void onReply(MessageModel messageModel);
    }

    private final Context context;
    private final List<MessageModel> messageModelList;
    private final MessageActionListener messageActionListener;

    public MessageAdapter(Context context, MessageActionListener messageActionListener) {
        this.context = context;
        this.messageActionListener = messageActionListener;
        messageModelList = new ArrayList<>();
    }

    public void add(MessageModel messageModel) {
        messageModelList.add(messageModel);
        notifyDataSetChanged();
    }

    public void clear() {
        messageModelList.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.message_row, parent, false);
        return new MyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        MessageModel messageModel = messageModelList.get(position);
        String text = messageModel.getMessage();
        if (messageModel.isEdited()) {
            text = text + " (edited)";
        }
        holder.msg.setText(text);

        if (messageModel.getReplyToText() != null && !messageModel.getReplyToText().isEmpty()) {
            holder.replyContainer.setVisibility(View.VISIBLE);
            holder.replySender.setText(messageModel.getReplyToSenderName());
            holder.replyText.setText(messageModel.getReplyToText());
        } else {
            holder.replyContainer.setVisibility(View.GONE);
        }

        // Format timestamp
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        String timeStr = sdf.format(new Date(messageModel.getTimestamp()));
        holder.time.setText(timeStr);

        boolean isSender = messageModel.getSenderId()
                .equals(FirebaseAuth.getInstance().getUid());

        if (isSender) {
            holder.main.setGravity(Gravity.END);
            holder.card.setBackgroundResource(R.drawable.bubble_sender);
            holder.msg.setTextColor(context.getResources().getColor(R.color.bubble_sender_text));
            holder.time.setTextColor(0xFFCCDDFF);
            if ("read".equals(messageModel.getStatus())) {
                holder.status.setText("Read");
            } else if ("delivered".equals(messageModel.getStatus())) {
                holder.status.setText("Delivered");
            } else {
                holder.status.setText("Sent");
            }
            holder.status.setVisibility(View.VISIBLE);
        } else {
            holder.main.setGravity(Gravity.START);
            holder.card.setBackgroundResource(R.drawable.bubble_receiver);
            holder.msg.setTextColor(context.getResources().getColor(R.color.bubble_receiver_text));
            holder.time.setTextColor(0xFFAAAACC);
            holder.status.setVisibility(View.GONE);
        }

        holder.itemView.setOnLongClickListener(v -> {
            android.widget.PopupMenu popupMenu = new android.widget.PopupMenu(context, holder.card);
            popupMenu.getMenu().add("Reply");
            if (isSender && !messageModel.isDeleted()) {
                popupMenu.getMenu().add("Edit");
                popupMenu.getMenu().add("Unsend");
            }
            popupMenu.setOnMenuItemClickListener(item -> {
                String title = item.getTitle().toString();
                if ("Reply".equals(title)) {
                    messageActionListener.onReply(messageModel);
                } else if ("Edit".equals(title)) {
                    messageActionListener.onEdit(messageModel);
                } else if ("Unsend".equals(title)) {
                    messageActionListener.onUnsend(messageModel);
                }
                return true;
            });
            popupMenu.show();
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return messageModelList.size();
    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {
        private TextView msg, time, status, replySender, replyText;
        private LinearLayout card;
        private LinearLayout main;
        private View replyContainer;

        public MyViewHolder(@NonNull View itemView) {
            super(itemView);
            msg = itemView.findViewById(R.id.message);
            time = itemView.findViewById(R.id.messageTime);
            status = itemView.findViewById(R.id.messageStatus);
            replyContainer = itemView.findViewById(R.id.replyContainer);
            replySender = itemView.findViewById(R.id.replySender);
            replyText = itemView.findViewById(R.id.replyText);
            card = itemView.findViewById(R.id.messageCard);
            main = itemView.findViewById(R.id.mainMessageLayout);
        }
    }
}
