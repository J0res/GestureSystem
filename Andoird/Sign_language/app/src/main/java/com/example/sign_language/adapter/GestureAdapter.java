package com.example.sign_language.adapter;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.sign_language.R;
import com.example.sign_language.model.AllGestureModel;

import java.util.ArrayList;
import java.util.List;

public class GestureAdapter extends RecyclerView.Adapter<GestureAdapter.GestureViewHolder> {

    private final List<AllGestureModel> gestureList = new ArrayList<>();
    private OnItemClickListener listener;

    private String currentLang = "ky";

    public GestureAdapter(Context context, List<AllGestureModel> initialData) {

        SharedPreferences prefs = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        currentLang = prefs.getString("isLanguage", "ky");

        if (initialData != null) {
            gestureList.addAll(initialData);
        }
    }

    public void updateData(List<AllGestureModel> newData) {

        gestureList.clear();

        if (newData != null) {
            gestureList.addAll(newData);
        }

        notifyDataSetChanged();
    }

    public void setLanguage(String lang) {
        this.currentLang = lang;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GestureViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.each_search, parent, false);

        return new GestureViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GestureViewHolder holder, int position) {

        if (position >= gestureList.size()) return;

        AllGestureModel gesture = gestureList.get(position);
        if (gesture == null) return;

        holder.nameTextView.setText(gesture.getNameSafe(currentLang));
        holder.categoryTextView.setText(gesture.getCategorySafe(currentLang));

        Glide.with(holder.itemView.getContext())
                .load(gesture.getVideo())
                .placeholder(R.drawable.icon)
                .error(R.drawable.icon)
                .centerCrop()
                .into(holder.imageView);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(gesture);
            }
        });
    }

    @Override
    public int getItemCount() {
        return gestureList.size();
    }

    @Override
    public long getItemId(int position) {
        AllGestureModel model = gestureList.get(position);

        if (model.getGestureId() != null) {
            return model.getGestureId().hashCode();
        }

        return position;
    }

    public interface OnItemClickListener {
        void onItemClick(AllGestureModel gesture);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    static class GestureViewHolder extends RecyclerView.ViewHolder {

        TextView nameTextView, categoryTextView;
        ImageView imageView;

        public GestureViewHolder(@NonNull View itemView) {
            super(itemView);

            nameTextView = itemView.findViewById(R.id.name_search);
            categoryTextView = itemView.findViewById(R.id.category_search);
            imageView = itemView.findViewById(R.id.image_search);
        }
    }
}