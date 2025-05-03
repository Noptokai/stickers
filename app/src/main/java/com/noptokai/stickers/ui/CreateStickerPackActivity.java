/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui;

import static com.noptokai.stickers.util.Util.MIME_TYPE_PNG;
import static com.noptokai.stickers.util.Util.MIME_TYPE_WEBP;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.format.Formatter;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.facebook.drawee.view.SimpleDraweeView;
import com.noptokai.stickers.BuildConfig;
import com.noptokai.stickers.R;
import com.noptokai.stickers.entity.NewStickerPack;
import com.noptokai.stickers.entity.StickerPack;
import com.noptokai.stickers.entity.StickerPackException;
import com.noptokai.stickers.ui.components.NewStickerPreviewAdapter;
import com.noptokai.stickers.usecase.StickerPackUseCase;

import java.util.List;


public class CreateStickerPackActivity extends BaseActivity {


    public static final String EXTRA_SHOW_UP_BUTTON = "show_up_button";
    private static final Uri DEFAULT_TRAY_IMAGE_URI = Uri.parse("android.resource://"+ BuildConfig.APPLICATION_ID + "/raw/" + R.raw.default_tray_image);

    private ImageButton trayImageButton;
    private RecyclerView recyclerView;
    private GridLayoutManager layoutManager;
    private NewStickerPreviewAdapter stickerPreviewAdapter;
    private int numColumns;

    private final NewStickerPack newStickerPack = new NewStickerPack();
    private StickerPackUseCase stickerPackUseCase;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickTrayImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::pickTrayImageCallBack);

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMultipleStickers =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(), this::pickMultipleStickersCallback);

    private final ViewTreeObserver.OnGlobalLayoutListener pageLayoutListener = new ViewTreeObserver.OnGlobalLayoutListener() {
        @Override
        public void onGlobalLayout() {
            setNumColumns(recyclerView.getWidth() / recyclerView.getContext().getResources().getDimensionPixelSize(R.dimen.sticker_pack_details_image_size));
        }
    };


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_sticker_pack);

        stickerPackUseCase = getAppContainer().useCase();

        SimpleDraweeView expandedStickerView = findViewById(R.id.sticker_details_expanded_sticker);
        layoutManager = new GridLayoutManager(this, 1);
        recyclerView = findViewById(R.id.sticker_list);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.getViewTreeObserver().addOnGlobalLayoutListener(pageLayoutListener);
        recyclerView.addOnScrollListener(dividerScrollListener);
        populateAdapter(expandedStickerView);

        trayImageButton = findViewById(R.id.tray_image_input);
        trayImageButton.setOnClickListener(this::setPackTrayIcon);
        trayImageButton.setImageURI(DEFAULT_TRAY_IMAGE_URI);
        newStickerPack.setTrayIconImageUri(DEFAULT_TRAY_IMAGE_URI);

        findViewById(R.id.fab).setOnClickListener(this::addStickers);
        findViewById(R.id.save_sticker_pack_button).setOnClickListener(this::saveStickerPack);

        boolean showUpButton = getIntent().getBooleanExtra(EXTRA_SHOW_UP_BUTTON, false);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(showUpButton);
            getSupportActionBar().setTitle(showUpButton ? getResources().getString(R.string.title_activity_create_sticker_pack) : getResources().getQuantityString(R.plurals.title_activity_sticker_packs_list, 1));
        }
    }

    private void pickTrayImageCallBack(final Uri uri){
        if (uri != null) {
            newStickerPack.setTrayIconImageUri(uri);
            trayImageButton.setImageURI(uri);
        }
    }

    private void pickMultipleStickersCallback(final List<Uri> uriList){
        if (uriList != null && !uriList.isEmpty()) {
            newStickerPack.addStickers(uriList);
            updatePackSize(uriList.size());
            stickerPreviewAdapter.notifyDataSetChanged();
        }
    }

    private void populateAdapter(SimpleDraweeView expandedStickerView) {
        if (stickerPreviewAdapter == null) {
            stickerPreviewAdapter = new NewStickerPreviewAdapter(getLayoutInflater(), R.drawable.sticker_error, getResources().getDimensionPixelSize(R.dimen.sticker_pack_details_image_size), getResources().getDimensionPixelSize(R.dimen.sticker_pack_details_image_padding), newStickerPack, expandedStickerView);
            recyclerView.setAdapter(stickerPreviewAdapter);
        }
    }

    private void setPackTrayIcon(View v){
        pickTrayImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(new ActivityResultContracts.PickVisualMedia.SingleMimeType(MIME_TYPE_PNG))
                .build());
    }

    private void addStickers(View v){
        pickMultipleStickers.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(new ActivityResultContracts.PickVisualMedia.SingleMimeType(MIME_TYPE_WEBP))
                .build());
    }

    private void saveStickerPack(View v) {
        String packName = ((EditText) findViewById(R.id.pack_name_input)).getText().toString();
        newStickerPack.setName(packName);
        String publisher = ((EditText) findViewById(R.id.author_input)).getText().toString();
        newStickerPack.setPublisher(publisher);
        boolean animated = ((CheckBox) findViewById(R.id.sticker_pack_animation_indicator)).isChecked();
        newStickerPack.setAnimatedStickerPack(animated);
        StickerPack insertedStickerPack = null;
        try {
            insertedStickerPack = stickerPackUseCase.createStickerPack(getApplicationContext(), newStickerPack);
        } catch (StickerPackException e) {
            Toast.makeText(getApplicationContext(), "Could not create sticker pack", Toast.LENGTH_LONG).show();
        }finally {
            Intent intent = new Intent(this, StickerPackListActivity.class);
            if(insertedStickerPack != null){
                intent.putExtra(StickerPackListActivity.EXTRA_NEW_STICKER_PACK_DATA, (Parcelable) insertedStickerPack);
                setResult(RESULT_OK, intent);
            }else{
                setResult(RESULT_CANCELED, intent);
            }
            finish();
        }
    }

    private void updatePackSize(int numStickersAdded){
        TextView packSizeTextView = findViewById(R.id.pack_size);
        int currentSize = Integer.parseInt(packSizeTextView.getText().toString().split(" ")[0]);
        packSizeTextView.setText(Formatter.formatShortFileSize(this, currentSize + numStickersAdded));
    }

    private void setNumColumns(int numColumns) {
        if (this.numColumns != numColumns) {
            layoutManager.setSpanCount(numColumns);
            this.numColumns = numColumns;
            if (stickerPreviewAdapter != null) {
                stickerPreviewAdapter.notifyDataSetChanged();
            }
        }
    }

    private final RecyclerView.OnScrollListener dividerScrollListener = new RecyclerView.OnScrollListener() {

        @Override
        public void onScrollStateChanged(@NonNull final RecyclerView recyclerView, final int newState) {
            super.onScrollStateChanged(recyclerView, newState);
            updateDivider(recyclerView);
        }

        @Override
        public void onScrolled(@NonNull final RecyclerView recyclerView, final int dx, final int dy) {
            super.onScrolled(recyclerView, dx, dy);
            updateDivider(recyclerView);
        }

        private void updateDivider(RecyclerView recyclerView) {
            View divider = findViewById(R.id.divider);
            if (divider != null) {
                boolean showDivider = recyclerView.computeVerticalScrollOffset() > 0;
                divider.setVisibility(showDivider ? View.VISIBLE : View.INVISIBLE);
            }
        }
    };

}
