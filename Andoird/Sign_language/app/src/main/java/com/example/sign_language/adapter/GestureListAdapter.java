package com.example.sign_language.adapter;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.sign_language.R;
import com.example.sign_language.model.GestureModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GestureListAdapter extends RecyclerView.Adapter<GestureListAdapter.GestureViewHolder> {

    private final List<GestureModel> gestureList = new ArrayList<>();
    private OnItemClickListener listener;

    private String currentLang = "ky";

    public GestureListAdapter(Context context) {
        setHasStableIds(true);

        SharedPreferences prefs = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        currentLang = prefs.getString("isLanguage", "ky");
    }

    public interface OnItemClickListener {
        void onClick(GestureModel model, int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<GestureModel> newList) {

        if (newList == null) return;

        List<GestureModel> filtered = new ArrayList<>();

        for (GestureModel model : newList) {
            if (model != null && !model.getName(currentLang).isEmpty()) {
                filtered.add(model);
            }
        }

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(
                new GestureDiffCallback(this.gestureList, filtered, currentLang)
        );

        this.gestureList.clear();
        this.gestureList.addAll(filtered);

        diffResult.dispatchUpdatesTo(this);
    }

    public List<GestureModel> getList() {
        return gestureList;
    }

    public void setLanguage(String lang) {
        this.currentLang = lang;
    }

    @NonNull
    @Override
    public GestureViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.each_gesture, parent, false);

        return new GestureViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GestureViewHolder holder, int position) {

        if (position >= gestureList.size()) return;

        GestureModel model = gestureList.get(position);

        holder.name.setText(model.getName(currentLang));

        Glide.with(holder.itemView.getContext())
                .load(model.getVideo())
                .placeholder(R.drawable.icon)
                .error(R.drawable.icon)
                .centerCrop()
                .into(holder.image);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(model, holder.getAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return gestureList.size();
    }

    @Override
    public long getItemId(int position) {
        GestureModel model = gestureList.get(position);

        if (model.getGestureId() != null) {
            return model.getGestureId().hashCode();
        }

        return position;
    }

    public void sortByName() {

        Collections.sort(gestureList, (g1, g2) ->
                g1.getName(currentLang).compareToIgnoreCase(g2.getName(currentLang))
        );

        notifyDataSetChanged();
    }

    static class GestureViewHolder extends RecyclerView.ViewHolder {

        TextView name;
        ImageView image;

        public GestureViewHolder(@NonNull View itemView) {
            super(itemView);

            name = itemView.findViewById(R.id.name_motion);
            image = itemView.findViewById(R.id.image_motion);
        }
    }

    static class GestureDiffCallback extends DiffUtil.Callback {

        private final List<GestureModel> oldList;
        private final List<GestureModel> newList;
        private final String lang;

        public GestureDiffCallback(List<GestureModel> oldList,
                                   List<GestureModel> newList,
                                   String lang) {
            this.oldList = oldList;
            this.newList = newList;
            this.lang = lang;
        }

        @Override
        public int getOldListSize() {
            return oldList.size();
        }

        @Override
        public int getNewListSize() {
            return newList.size();
        }

        @Override
        public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {

            GestureModel oldItem = oldList.get(oldItemPosition);
            GestureModel newItem = newList.get(newItemPosition);

            if (oldItem.getGestureId() != null && newItem.getGestureId() != null) {
                return oldItem.getGestureId().equals(newItem.getGestureId());
            }

            return oldItem.getName(lang).equals(newItem.getName(lang));
        }

        @Override
        public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {

            GestureModel oldItem = oldList.get(oldItemPosition);
            GestureModel newItem = newList.get(newItemPosition);

            return oldItem.getName(lang).equals(newItem.getName(lang)) &&
                    oldItem.getVideo().equals(newItem.getVideo());
        }
    }
}