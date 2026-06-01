package com.example.sign_language.neural_network;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.sign_language.R;

import java.util.ArrayList;
import java.util.List;

public class GestureHistoryAdapter
        extends RecyclerView.Adapter<GestureHistoryAdapter.Holder> {

    private final List<String> items = new ArrayList<>();

    private static final int MAX_SIZE = 10;

    public GestureHistoryAdapter() {
        setHasStableIds(true);
    }

    public void add(String gesture) {

        if (gesture == null || gesture.trim().isEmpty()) return;

        if (!items.isEmpty() && items.get(0).equals(gesture)) return;

        items.add(0, gesture);

        if (items.size() > MAX_SIZE) {
            items.remove(items.size() - 1);
        }

        notifyItemInserted(0);
    }

    public void clear() {
        items.clear();
        notifyDataSetChanged();
    }

    public void removeLast() {
        if (items.isEmpty()) return;

        items.remove(0);
        notifyItemRemoved(0);
    }

    @Override
    public Holder onCreateViewHolder(ViewGroup parent, int viewType) {

        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);

        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(Holder h, int pos) {
        String item = items.get(pos);

        if (h.text != null) {
            h.text.setText(item);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).hashCode();
    }

    static class Holder extends RecyclerView.ViewHolder {

        TextView text;

        Holder(View v) {
            super(v);
            text = v.findViewById(R.id.itemText);
        }
    }
}