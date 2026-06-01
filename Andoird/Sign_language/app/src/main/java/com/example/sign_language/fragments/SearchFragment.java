package com.example.sign_language.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.MatrixCursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.widget.SearchView;
import androidx.cursoradapter.widget.SimpleCursorAdapter;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sign_language.R;
import com.example.sign_language.adapter.GestureAdapter;
import com.example.sign_language.auxiliary.HintsDialog;
import com.example.sign_language.model.AllGestureModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.*;

public class SearchFragment extends Fragment {

    private SearchView searchView;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView noResultsText;
    private Chip chipName, chipCategory;
    private ChipGroup searchTypeGroup;

    private GestureAdapter adapter;
    private HintsDialog hintsDialog;
    private ImageButton btnHints;

    private final List<AllGestureModel> fullList = new ArrayList<>();
    private final List<AllGestureModel> filteredList = new ArrayList<>();
    private final List<String> categoryList = new ArrayList<>();

    private SimpleCursorAdapter suggestionAdapter;

    private String currentLang = "ky";

    private android.os.Handler handler = new android.os.Handler();
    private Runnable searchRunnable;
    private static final long SEARCH_DELAY = 300;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_search, container, false);

        SharedPreferences prefs = requireContext()
                .getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        currentLang = prefs.getString("isLanguage", "ky");

        initViews(view);
        setupRecyclerView();
        setupSuggestions();
        setupSearch();
        setupSearchModeSwitch();

        loadAllGestures();

        btnHints.setOnClickListener(v -> {
            hintsDialog = new HintsDialog(requireActivity());
            hintsDialog.setMoveDescription(getString(R.string.Description_search));
            hintsDialog.setMoveImage(R.drawable.movesearch);
            hintsDialog.show();
        });

        return view;
    }

    private void initViews(View view) {
        searchView = view.findViewById(R.id.gestures_search);
        recyclerView = view.findViewById(R.id.recyclerViewSearch);
        progressBar = view.findViewById(R.id.progress_bar_search);
        noResultsText = view.findViewById(R.id.no_results_text);

        chipName = view.findViewById(R.id.chip_name);
        chipCategory = view.findViewById(R.id.chip_category);
        searchTypeGroup = view.findViewById(R.id.search_type_group);

        btnHints = view.findViewById(R.id.btn_hints);
        searchView.clearFocus();
    }

    private void setupRecyclerView() {
        adapter = new GestureAdapter(getContext(), filteredList);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        recyclerView.setOnTouchListener((v, event) -> {
            searchView.clearFocus();
            return false;
        });

        adapter.setOnItemClickListener(gesture -> {

            Intent intent = new Intent(requireContext(),
                    FullscreenGestureActivity.class);

            intent.putExtra("video", gesture.getVideo());
            intent.putExtra("name", gesture.getName(currentLang));

            startActivity(intent);
        });
    }

    private void setupSuggestions() {
        suggestionAdapter = new SimpleCursorAdapter(
                getContext(),
                android.R.layout.simple_list_item_1,
                null,
                new String[]{"suggestion"},
                new int[]{android.R.id.text1},
                0
        );

        searchView.setSuggestionsAdapter(suggestionAdapter);

        searchView.setOnSuggestionListener(new SearchView.OnSuggestionListener() {
            @Override
            public boolean onSuggestionSelect(int position) {
                return false;
            }

            @Override
            public boolean onSuggestionClick(int position) {
                MatrixCursor cursor = (MatrixCursor) suggestionAdapter.getCursor();
                if (cursor != null && cursor.moveToPosition(position)) {
                    String suggestion = cursor.getString(1);
                    searchView.setQuery(suggestion, true);
                }
                return true;
            }
        });
    }

    private void setupSearch() {

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {

            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {

                if (TextUtils.isEmpty(newText)) {
                    handler.removeCallbacks(searchRunnable);

                    filteredList.clear();
                    adapter.updateData(filteredList);
                    suggestionAdapter.changeCursor(null);
                    noResultsText.setVisibility(View.GONE);

                } else {

                    handler.removeCallbacks(searchRunnable);

                    searchRunnable = () -> {
                        updateSuggestions(newText);
                        performSearch(newText);
                    };

                    handler.postDelayed(searchRunnable, SEARCH_DELAY);
                }

                return true;
            }
        });
    }

    private void setupSearchModeSwitch() {
        searchTypeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            searchView.setQuery("", false);
            suggestionAdapter.changeCursor(null);
            filteredList.clear();
            adapter.updateData(filteredList);
            noResultsText.setVisibility(View.GONE);
        });
    }

    private void loadAllGestures() {
        progressBar.setVisibility(View.VISIBLE);

        FirebaseFirestore.getInstance()
                .collection("AllGestures")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {

                    fullList.clear();
                    categoryList.clear();

                    HashSet<String> uniqueCategories = new HashSet<>();

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        AllGestureModel gesture = doc.toObject(AllGestureModel.class);

                        if (gesture != null) {
                            fullList.add(gesture);

                            String category = gesture.getCategorySafe(currentLang);
                            if (!category.isEmpty()) {
                                uniqueCategories.add(category);
                            }
                        }
                    }

                    categoryList.addAll(uniqueCategories);
                    Collections.sort(categoryList);

                    progressBar.setVisibility(View.GONE);
                });
    }

    private void performSearch(String query) {

        filteredList.clear();

        boolean isSearchByName = chipName.isChecked();

        for (AllGestureModel g : fullList) {
            if (g.matchesQuery(query, currentLang, isSearchByName)) {
                filteredList.add(g);
            }
        }

        sortResults(query.toLowerCase());
        adapter.updateData(filteredList);

        noResultsText.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void sortResults(String query) {

        Collections.sort(filteredList, (a, b) -> {

            String nameA = a.getNameSafe(currentLang).toLowerCase();
            String nameB = b.getNameSafe(currentLang).toLowerCase();

            boolean aStarts = nameA.startsWith(query);
            boolean bStarts = nameB.startsWith(query);

            if (aStarts && !bStarts) return -1;
            if (!aStarts && bStarts) return 1;

            return nameA.compareTo(nameB);
        });
    }

    private void updateSuggestions(String query) {

        boolean isSearchByName = chipName.isChecked();

        MatrixCursor cursor;

        if (isSearchByName) {
            cursor = getNameSuggestions(query);
        } else {
            cursor = getCategorySuggestions(query);
        }

        suggestionAdapter.changeCursor(cursor);
    }

    private MatrixCursor getNameSuggestions(String query) {

        String[] columns = new String[]{"_id", "suggestion"};
        MatrixCursor cursor = new MatrixCursor(columns);

        List<String> suggestions = new ArrayList<>();

        for (AllGestureModel g : fullList) {
            String name = g.getNameSafe(currentLang);

            if (name.toLowerCase().contains(query.toLowerCase())) {
                suggestions.add(name);
            }
        }

        List<String> unique = new ArrayList<>(new HashSet<>(suggestions));
        Collections.sort(unique);

        int limit = Math.min(unique.size(), 5);

        for (int i = 0; i < limit; i++) {
            cursor.addRow(new Object[]{i, unique.get(i)});
        }

        return cursor;
    }

    private MatrixCursor getCategorySuggestions(String query) {

        String[] columns = new String[]{"_id", "suggestion"};
        MatrixCursor cursor = new MatrixCursor(columns);

        List<String> filtered = new ArrayList<>();

        for (String category : categoryList) {
            if (category.toLowerCase().contains(query.toLowerCase())) {
                filtered.add(category);
            }
        }

        Collections.sort(filtered);

        int limit = Math.min(filtered.size(), 5);

        for (int i = 0; i < limit; i++) {
            cursor.addRow(new Object[]{i, filtered.get(i)});
        }

        return cursor;
    }

    @Override
    public void onResume() {
        super.onResume();

        SharedPreferences prefs = requireContext()
                .getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);

        String newLang = prefs.getString("isLanguage", "ky");

        if (!newLang.equals(currentLang)) {
            currentLang = newLang;

            adapter.setLanguage(currentLang);
            loadAllGestures();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
    }
}