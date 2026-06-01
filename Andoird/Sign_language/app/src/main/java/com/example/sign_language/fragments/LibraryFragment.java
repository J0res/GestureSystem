package com.example.sign_language.fragments;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.*;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.example.sign_language.R;
import com.example.sign_language.adapter.SelectedTopicSingleton;
import com.example.sign_language.adapter.TopicsListAdapter;
import com.example.sign_language.model.TopicsListModel;
import com.example.sign_language.viewmodel.TopicsListViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.List;

public class LibraryFragment extends Fragment
        implements TopicsListAdapter.OnItemClickedListner {

    private TextView numLevel, emptyText;
    private ProgressBar progressBar;
    private RecyclerView recyclerView;

    private TopicsListViewModel viewModel;
    private TopicsListAdapter adapter;

    private DatabaseReference levelRef;
    private ValueEventListener levelListener;

    private int userLevel = 1;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_library, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        setupRecycler();

        viewModel = new ViewModelProvider(this).get(TopicsListViewModel.class);

        observeViewModel();

        viewModel.loadTopics();

        listenUserLevel();
    }

    private void initViews(View view) {
        numLevel = view.findViewById(R.id.library_numLevel);
        progressBar = view.findViewById(R.id.quizListProgressbar);
        emptyText = view.findViewById(R.id.emptyText);
        recyclerView = view.findViewById(R.id.listQuizRecyclerview);
    }

    private void setupRecycler() {
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TopicsListAdapter(requireContext(), this);
        recyclerView.setAdapter(adapter);
    }

    private void observeViewModel() {

        viewModel.getTopics().observe(getViewLifecycleOwner(), list -> {
            if (list == null || list.isEmpty()) {
                showEmptyState();
            } else {
                showList(list);
            }
        });

        viewModel.getProgress().observe(getViewLifecycleOwner(), progress -> {
            adapter.setProgress(progress);
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(),
                isLoading -> progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE));

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void listenUserLevel() {

        String userId = FirebaseAuth.getInstance().getUid();

        if (userId == null) return;

        levelRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId)
                .child("level");

        levelListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!snapshot.exists()) return;

                Object value = snapshot.getValue();

                int level = 1;

                if (value instanceof Long) {
                    level = ((Long) value).intValue();
                } else if (value instanceof String) {
                    try {
                        level = Integer.parseInt((String) value);
                    } catch (Exception ignored) {}
                }

                userLevel = level;

                numLevel.setText(String.valueOf(level));

                adapter.setUserLevel(level);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(),
                        error.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        };

        levelRef.addValueEventListener(levelListener);
    }

    private void showEmptyState() {
        emptyText.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    private void showList(List<TopicsListModel> list) {
        emptyText.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
        adapter.setTopicsListModelList(list);
    }

    @Override
    public void onItemClick(int position) {

        List<TopicsListModel> list = adapter.getList();

        if (list == null || position >= list.size()) return;

        TopicsListModel model = list.get(position);

        if (model.isLocked(userLevel)) {
            Toast.makeText(getContext(),
                    getString(R.string.topic_locked),
                    Toast.LENGTH_SHORT).show();
            return;
        }

        SelectedTopicSingleton.getInstance()
                .setSelectedTopic(model.getSelection());

        Intent intent = new Intent(requireActivity(), ListActivity.class);
        intent.putExtra("topicTitle", model.getTitle());
        intent.putExtra("selectionTopic", model.getSelection());

        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (levelRef != null && levelListener != null) {
            levelRef.removeEventListener(levelListener);
        }
    }
}