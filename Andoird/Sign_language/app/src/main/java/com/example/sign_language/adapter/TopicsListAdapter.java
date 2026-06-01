package com.example.sign_language.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.sign_language.R;
import com.example.sign_language.model.TopicsListModel;

import java.util.*;

public class TopicsListAdapter extends RecyclerView.Adapter<TopicsListAdapter.TopicsListViewHolder> {

    private List<TopicsListModel> topicsListModelList = new ArrayList<>();
    private final OnItemClickedListner listener;
    private final Context context;

    private int userLevel = 1;

    private Map<String, TopicProgress> progressMap = new HashMap<>();

    public TopicsListAdapter(Context context, OnItemClickedListner listener) {
        this.context = context;
        this.listener = listener;

        setHasStableIds(true);
    }

    public void setTopicsListModelList(List<TopicsListModel> list) {

        if (list == null) {
            topicsListModelList.clear();
        } else {
            topicsListModelList = list;
        }

        notifyDataSetChanged();
    }

    public void setProgress(Map<String, TopicProgress> progress) {
        if (progress == null) {
            this.progressMap = new HashMap<>();
        } else {
            this.progressMap = progress;
        }

        notifyDataSetChanged();
    }

    public void setUserLevel(int level) {
        this.userLevel = level;
        notifyDataSetChanged();
    }

    public List<TopicsListModel> getList() {
        return topicsListModelList;
    }


    @Override
    public long getItemId(int position) {

        if (topicsListModelList == null || position >= topicsListModelList.size()) {
            return position;
        }

        TopicsListModel model = topicsListModelList.get(position);

        return model.getTopicsId() != null
                ? model.getTopicsId().hashCode()
                : model.getTitle().hashCode();
    }

    @NonNull
    @Override
    public TopicsListViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(context)
                .inflate(R.layout.each_topics, parent, false);

        return new TopicsListViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TopicsListViewHolder holder, int position) {

        if (topicsListModelList == null || position >= topicsListModelList.size()) return;

        TopicsListModel model = topicsListModelList.get(position);

        int resId = context.getResources().getIdentifier(
                "topic_" + model.getSelection(),
                "string",
                context.getPackageName()
        );

        if (resId != 0) {
            holder.title.setText(context.getString(resId));
        } else {
            holder.title.setText(model.getTitle());
        }

        holder.position.setText(model.getPosition());

        Glide.with(context)
                .load(model.getImage())
                .placeholder(R.drawable.icon)
                .error(R.drawable.icon)
                .into(holder.topicsImage);

        TopicProgress progress = progressMap.get(model.getSelection());

        int bestScore = 0;

        if (progress != null) {
            bestScore = progress.getBestScore();
        }

        bestScore = Math.max(0, Math.min(bestScore, 100));

        holder.estimation.setText(bestScore + "%");
        holder.progressBar.setIndeterminate(false);
        holder.progressBar.setProgress(bestScore);

        boolean isLocked = model.getRequiredLevel() > userLevel;

        if (isLocked) {
            holder.constraintLayout.setAlpha(0.5f);
            holder.lockIcon.setVisibility(View.VISIBLE);
        } else {
            holder.constraintLayout.setAlpha(1f);
            holder.lockIcon.setVisibility(View.GONE);
        }

        holder.constraintLayout.setOnClickListener(v -> {

            if (isLocked) {
                Toast.makeText(context,
                        context.getString(R.string.topic_locked),
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (listener != null) {
                listener.onItemClick(holder.getAdapterPosition());
            }
        });
    }


    @Override
    public int getItemCount() {
        return topicsListModelList == null ? 0 : topicsListModelList.size();
    }

    public static class TopicsListViewHolder extends RecyclerView.ViewHolder {

        TextView title, estimation, position;
        ImageView topicsImage, lockIcon;
        ProgressBar progressBar;
        ConstraintLayout constraintLayout;

        public TopicsListViewHolder(@NonNull View itemView) {
            super(itemView);

            title = itemView.findViewById(R.id.topicsTitleList);
            estimation = itemView.findViewById(R.id.topicsEstimationList);
            progressBar = itemView.findViewById(R.id.topicProgressBarResult);
            topicsImage = itemView.findViewById(R.id.topicsImageList);
            constraintLayout = itemView.findViewById(R.id.constraintLayout);
            position = itemView.findViewById(R.id.topicsPositionList);
            lockIcon = itemView.findViewById(R.id.lockIcon);
        }
    }

    public interface OnItemClickedListner {
        void onItemClick(int position);
    }
}