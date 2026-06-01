package com.example.sign_language.adapter;

import android.content.Context;
import android.database.Cursor;
import android.view.View;
import android.widget.TextView;

import androidx.cursoradapter.widget.CursorAdapter;

import com.example.sign_language.R;

public class SearchSuggestionAdapter extends CursorAdapter {

    public SearchSuggestionAdapter(Context context, Cursor c) {
        super(context, c, false);
    }

    @Override
    public View newView(Context context, Cursor cursor, android.view.ViewGroup parent) {
        return View.inflate(context, R.layout.item_suggestion, null);
    }

    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        TextView text = view.findViewById(R.id.suggestion_text);
        String suggestion = cursor.getString(cursor.getColumnIndexOrThrow("suggestion"));
        text.setText(suggestion);
    }
}