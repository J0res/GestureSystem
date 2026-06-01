package com.example.sign_language.auxiliary;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.example.sign_language.R;

public class HintsDialog {

    private Dialog dialog;
    private ImageView moveImage;
    private TextView moveDescription;
    private Button okButton;

    private final Activity activity;

    public HintsDialog(Activity activity) {
        this.activity = activity;
        init();
    }

    private void init() {
        dialog = new Dialog(activity);

        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_list_custom);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        dialog.setCancelable(true);

        moveImage = dialog.findViewById(R.id.move_image);
        moveDescription = dialog.findViewById(R.id.move_description);
        okButton = dialog.findViewById(R.id.ok_button);

        okButton.setOnClickListener(v -> dismiss());
    }

    public void show() {
        if (activity == null || activity.isFinishing()) return;

        if (dialog != null && !dialog.isShowing()) {
            dialog.show();
        }
    }

    public void dismiss() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }

    public void setMoveDescription(String description) {
        if (moveDescription != null) {
            moveDescription.setText(description);
        }
    }

    public void setMoveImage(int drawableResId) {
        if (moveImage == null) return;

        Glide.with(activity)
                .asGif()
                .load(drawableResId)
                .placeholder(R.drawable.icon)
                .error(R.drawable.icon)
                .into(moveImage);
    }

    public void setMoveImage(String url) {
        Glide.with(activity)
                .load(url)
                .into(moveImage);
    }

    public void setCancelable(boolean cancelable) {
        if (dialog != null) {
            dialog.setCancelable(cancelable);
        }
    }

    public void setOkButtonClickListener(View.OnClickListener listener) {
        if (okButton != null) {
            okButton.setOnClickListener(listener);
        }
    }
}