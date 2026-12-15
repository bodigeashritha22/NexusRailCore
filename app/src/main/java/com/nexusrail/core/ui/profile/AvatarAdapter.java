package com.nexusrail.core.ui.profile;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.nexusrail.core.R;

public class AvatarAdapter extends RecyclerView.Adapter<AvatarAdapter.AvatarViewHolder> {

    private final String[] avatars;
    private final OnAvatarClickListener listener;
    private int selectedPosition = RecyclerView.NO_POSITION;

    public interface OnAvatarClickListener {
        void onAvatarClick(String url);
    }

    public AvatarAdapter(String[] avatars, String currentUrl, OnAvatarClickListener listener) {
        this.avatars = avatars;
        this.listener = listener;
        
        if (currentUrl != null) {
            for (int i = 0; i < avatars.length; i++) {
                if (currentUrl.equals(avatars[i])) {
                    selectedPosition = i;
                    break;
                }
            }
        }
    }

    @NonNull
    @Override
    public AvatarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_avatar, parent, false);
        return new AvatarViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AvatarViewHolder holder, int position) {
        String avatarName = avatars[position];
        holder.ivAvatar.setPadding(0, 0, 0, 0);
        holder.ivAvatar.setBackground(null);

        // Map the string name (e.g. "avatar1") to the local drawable resource
        int resId = holder.itemView.getContext().getResources().getIdentifier(
                avatarName, "drawable", holder.itemView.getContext().getPackageName());

        if (resId != 0) {
            holder.ivAvatar.setImageResource(resId);
        } else {
            holder.ivAvatar.setImageResource(R.drawable.ic_default_avatar);
        }

        // Apply selected ring state
        boolean isSelected = position == selectedPosition;
        holder.ivAvatar.setSelected(isSelected);
        holder.ivAvatar.setScaleX(isSelected ? 1.12f : 1.0f);
        holder.ivAvatar.setScaleY(isSelected ? 1.12f : 1.0f);

        // Selection logic
        holder.itemView.setOnClickListener(v -> {
            int previousSelected = selectedPosition;
            selectedPosition = holder.getAdapterPosition();

            if (previousSelected != RecyclerView.NO_POSITION) {
                notifyItemChanged(previousSelected);
            }
            notifyItemChanged(selectedPosition);
            playSelectAnimation(holder.ivAvatar);

            if (listener != null) {
                listener.onAvatarClick(avatarName);
            }
        });
    }

    @Override
    public int getItemCount() {
        return avatars.length;
    }

    /**
     * Plays a scale bounce animation on the given view to give tactile feedback
     * when an avatar is selected.
     */
    private void playSelectAnimation(View view) {
        // Shrink slightly first, then overshoot back to a larger scale
        ObjectAnimator scaleDownX = ObjectAnimator.ofFloat(view, "scaleX", 1.0f, 0.85f);
        ObjectAnimator scaleDownY = ObjectAnimator.ofFloat(view, "scaleY", 1.0f, 0.85f);
        ObjectAnimator scaleUpX   = ObjectAnimator.ofFloat(view, "scaleX", 0.85f, 1.12f);
        ObjectAnimator scaleUpY   = ObjectAnimator.ofFloat(view, "scaleY", 0.85f, 1.12f);

        AnimatorSet shrink = new AnimatorSet();
        shrink.playTogether(scaleDownX, scaleDownY);
        shrink.setDuration(100);

        AnimatorSet expand = new AnimatorSet();
        expand.playTogether(scaleUpX, scaleUpY);
        expand.setDuration(250);
        expand.setInterpolator(new OvershootInterpolator(2.5f));

        AnimatorSet full = new AnimatorSet();
        full.playSequentially(shrink, expand);
        full.start();
    }

    /**
     * Local drawable names. Ensure you have avatar1.png to avatar6.png 
     * in your res/drawable folder.
     */
    public static final String[] PRESET_AVATARS = {
            "avatar1", "avatar2", "avatar3", "avatar4", "avatar5", "avatar6"
    };

    static class AvatarViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar;

        AvatarViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatarItem);
        }
    }
}